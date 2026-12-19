package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AssessmentInput
import com.example.data.model.ChestPainType
import com.example.data.model.GenderOption
import com.example.data.model.PatientProfile
import com.example.data.model.PredictionResult
import com.example.data.model.RestingEcgType
import com.example.data.model.RiskAssessment
import com.example.data.model.StSlopeType
import com.example.data.model.VitalRecord
import com.example.ml.HeartRiskModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HeartCareRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google to access health records.")
        check(uid == expectedUid) { "Active account changed; refusing cross-user operation." }
        return uid
    }

    fun observeProfile(userId: String): Flow<PatientProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PatientProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun upsertProfile(
        userId: String,
        fullName: String,
        email: String,
        dateOfBirthYear: Long,
        gender: GenderOption,
        bloodGroup: String,
        emergencyContactName: String,
        emergencyContactPhone: String,
        physicianName: String,
        existsAlready: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = fullName.trim().take(100)
            val safeEmail = email.trim().take(160)
            val safeDob = if (dateOfBirthYear in 1900L..2026L) dateOfBirthYear else 0L
            val docRef = db.collection("users").document(uid)
            if (existsAlready) {
                docRef.update(
                    mapOf(
                        "fullName" to safeName,
                        "email" to safeEmail,
                        "dateOfBirthYear" to safeDob,
                        "gender" to gender.code,
                        "bloodGroup" to bloodGroup.trim().take(16),
                        "emergencyContactName" to emergencyContactName.trim().take(100),
                        "emergencyContactPhone" to emergencyContactPhone.trim().take(32),
                        "physicianName" to physicianName.trim().take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to safeName,
                        "email" to safeEmail,
                        "dateOfBirthYear" to safeDob,
                        "gender" to gender.code,
                        "bloodGroup" to bloodGroup.trim().take(16),
                        "emergencyContactName" to emergencyContactName.trim().take(100),
                        "emergencyContactPhone" to emergencyContactPhone.trim().take(32),
                        "physicianName" to physicianName.trim().take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existsAlready) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAssessments(userId: String): Flow<List<RiskAssessment>> = flow {
        val path = "users/$userId/assessments"
        emitAll(
            db.collection("users").document(userId).collection("assessments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RiskAssessment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveAssessment(
        userId: String,
        input: AssessmentInput,
        result: PredictionResult
    ): Result<RiskAssessment> {
        var path = "users/$userId/assessments"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("assessments").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "age" to input.age.coerceIn(18, 110).toLong(),
                "sex" to if (input.sexMale) 1L else 0L,
                "chestPainType" to input.chestPainType.code.toLong(),
                "restingBp" to input.restingBp.coerceIn(70, 260).toLong(),
                "cholesterol" to input.cholesterol.coerceIn(80, 650).toLong(),
                "fastingBloodSugarHigh" to input.fastingBloodSugarHigh,
                "restingEcg" to input.restingEcg.code.toLong(),
                "maxHeartRate" to input.maxHeartRate.coerceIn(50, 240).toLong(),
                "exerciseAngina" to input.exerciseAngina,
                "oldpeak" to input.oldpeak.coerceIn(0.0, 8.0),
                "stSlope" to input.stSlope.code.toLong(),
                "riskProbability" to result.probability.coerceIn(0.0, 1.0),
                "riskCategory" to result.category.name,
                "modelName" to result.modelName.take(100),
                "summaryText" to result.summaryText.take(1500),
                "aiInsight" to "",
                "urgentSymptomsFlag" to result.urgentSymptomsFlag,
                "topFactors" to result.topFactorStrings.take(8),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val saved = RiskAssessment(
                id = docRef.id,
                userId = uid,
                age = input.age.coerceIn(18, 110).toLong(),
                sex = if (input.sexMale) 1L else 0L,
                chestPainType = input.chestPainType.code.toLong(),
                restingBp = input.restingBp.coerceIn(70, 260).toLong(),
                cholesterol = input.cholesterol.coerceIn(80, 650).toLong(),
                fastingBloodSugarHigh = input.fastingBloodSugarHigh,
                restingEcg = input.restingEcg.code.toLong(),
                maxHeartRate = input.maxHeartRate.coerceIn(50, 240).toLong(),
                exerciseAngina = input.exerciseAngina,
                oldpeak = input.oldpeak.coerceIn(0.0, 8.0),
                stSlope = input.stSlope.code.toLong(),
                riskProbability = result.probability.coerceIn(0.0, 1.0),
                riskCategory = result.category.name,
                modelName = result.modelName.take(100),
                summaryText = result.summaryText.take(1500),
                aiInsight = "",
                urgentSymptomsFlag = result.urgentSymptomsFlag,
                topFactors = result.topFactorStrings.take(8)
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAssessmentAiInsight(
        userId: String,
        assessmentId: String,
        aiInsight: String
    ): Result<Unit> {
        val path = "users/$userId/assessments/$assessmentId"
        return try {
            val uid = requireUserId(userId)
            require(assessmentId.isNotBlank()) { "Assessment ID cannot be blank." }
            db.collection("users").document(uid).collection("assessments").document(assessmentId)
                .update(
                    mapOf(
                        "aiInsight" to aiInsight.take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAssessment(userId: String, assessmentId: String): Result<Unit> {
        val path = "users/$userId/assessments/$assessmentId"
        return try {
            val uid = requireUserId(userId)
            require(assessmentId.isNotBlank()) { "Assessment ID cannot be blank." }
            db.collection("users").document(uid).collection("assessments").document(assessmentId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeVitals(userId: String): Flow<List<VitalRecord>> = flow {
        val path = "users/$userId/vitals"
        emitAll(
            db.collection("users").document(userId).collection("vitals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VitalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addVital(
        userId: String,
        systolicBp: Int,
        diastolicBp: Int,
        heartRate: Int,
        note: String
    ): Result<Unit> {
        var path = "users/$userId/vitals"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("vitals").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "systolicBp" to systolicBp.coerceIn(60, 280).toLong(),
                    "diastolicBp" to diastolicBp.coerceIn(30, 180).toLong(),
                    "heartRate" to heartRate.coerceIn(30, 240).toLong(),
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVital(userId: String, vitalId: String): Result<Unit> {
        val path = "users/$userId/vitals/$vitalId"
        return try {
            val uid = requireUserId(userId)
            require(vitalId.isNotBlank()) { "Vital ID cannot be blank." }
            db.collection("users").document(uid).collection("vitals").document(vitalId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun loadSampleRecords(userId: String): Result<Unit> {
        return try {
            val sampleAssessments = listOf(
                AssessmentInput(
                    age = 36, sexMale = false, chestPainType = ChestPainType.NON_ANGINAL,
                    restingBp = 116, cholesterol = 178, fastingBloodSugarHigh = false,
                    restingEcg = RestingEcgType.NORMAL, maxHeartRate = 172,
                    exerciseAngina = false, oldpeak = 0.0, stSlope = StSlopeType.UPSLOPING
                ),
                AssessmentInput(
                    age = 52, sexMale = true, chestPainType = ChestPainType.ATYPICAL_ANGINA,
                    restingBp = 136, cholesterol = 228, fastingBloodSugarHigh = false,
                    restingEcg = RestingEcgType.ST_T_ABNORMALITY, maxHeartRate = 146,
                    exerciseAngina = false, oldpeak = 1.0, stSlope = StSlopeType.FLAT
                ),
                AssessmentInput(
                    age = 61, sexMale = true, chestPainType = ChestPainType.TYPICAL_ANGINA,
                    restingBp = 152, cholesterol = 264, fastingBloodSugarHigh = true,
                    restingEcg = RestingEcgType.LV_HYPERTROPHY, maxHeartRate = 124,
                    exerciseAngina = true, oldpeak = 2.1, stSlope = StSlopeType.DOWNSLOPING
                )
            )
            for (sample in sampleAssessments) {
                val res = HeartRiskModel.predict(sample)
                saveAssessment(userId, sample, res).getOrThrow()
            }
            val sampleVitals = listOf(
                Triple(118, 76, 66) to "Morning resting check",
                Triple(124, 80, 72) to "Afternoon clinic visit",
                Triple(132, 84, 78) to "After busy workday",
                Triple(120, 78, 68) to "Post-walk recovery"
            )
            for ((triple, note) in sampleVitals) {
                addVital(userId, triple.first, triple.second, triple.third, note).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
