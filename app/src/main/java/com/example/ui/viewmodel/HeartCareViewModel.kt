package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.HeartAiService
import com.example.data.firebase.HeartCareRepository
import com.example.data.model.AssessmentInput
import com.example.data.model.FactorContribution
import com.example.data.model.GenderOption
import com.example.data.model.PatientProfile
import com.example.data.model.RiskAssessment
import com.example.data.model.VitalRecord
import com.example.ml.HeartRiskModel
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiInsightState {
    data object Idle : AiInsightState
    data object Loading : AiInsightState
    data class Streaming(val text: String) : AiInsightState
    data class Success(val text: String) : AiInsightState
    data class Error(val message: String) : AiInsightState
}

class HeartCareViewModel(
    private val repository: HeartCareRepository,
    private val aiService: HeartAiService,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String
) : ViewModel() {

    val profileState: StateFlow<DataUiState<PatientProfile?>> = repository.observeProfile(currentUserId)
        .map<PatientProfile?, DataUiState<PatientProfile?>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val assessmentsState: StateFlow<DataUiState<List<RiskAssessment>>> =
        repository.observeAssessments(currentUserId)
            .map<List<RiskAssessment>, DataUiState<List<RiskAssessment>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load assessments"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val vitalsState: StateFlow<DataUiState<List<VitalRecord>>> =
        repository.observeVitals(currentUserId)
            .map<List<VitalRecord>, DataUiState<List<VitalRecord>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(DataUiState.Error((firestoreError ?: error).message ?: "Failed to load vitals"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    private val _selectedAssessment = MutableStateFlow<RiskAssessment?>(null)
    val selectedAssessment: StateFlow<RiskAssessment?> = _selectedAssessment.asStateFlow()

    private val _selectedContributions = MutableStateFlow<List<FactorContribution>>(emptyList())
    val selectedContributions: StateFlow<List<FactorContribution>> = _selectedContributions.asStateFlow()

    private val _aiInsightState = MutableStateFlow<AiInsightState>(AiInsightState.Idle)
    val aiInsightState: StateFlow<AiInsightState> = _aiInsightState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _showEmergencyDialog = MutableStateFlow(false)
    val showEmergencyDialog: StateFlow<Boolean> = _showEmergencyDialog.asStateFlow()

    private var aiJob: Job? = null

    init {
        ensureProfileInitialized()
    }

    private fun ensureProfileInitialized() {
        viewModelScope.launch {
            // Collect nothing blocking; only seed profile if missing when user saves or first sign-in check
            repository.observeProfile(currentUserId)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                }
                .collect { existing ->
                    if (existing == null && (initialDisplayName.isNotBlank() || initialEmail.isNotBlank())) {
                        repository.upsertProfile(
                            userId = currentUserId,
                            fullName = initialDisplayName.ifBlank { "HeartCare Patient" },
                            email = initialEmail,
                            dateOfBirthYear = 0L,
                            gender = GenderOption.UNSPECIFIED,
                            bloodGroup = "",
                            emergencyContactName = "",
                            emergencyContactPhone = "",
                            physicianName = "",
                            existsAlready = false
                        )
                    }
                    return@collect
                }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun triggerEmergencyDialog(show: Boolean) {
        _showEmergencyDialog.value = show
    }

    fun openAssessment(assessment: RiskAssessment) {
        aiJob?.cancel()
        _selectedAssessment.value = assessment
        val reconstructed = HeartRiskModel.predict(
            AssessmentInput(
                age = assessment.age.toInt(),
                sexMale = assessment.sex == 1L,
                chestPainType = com.example.data.model.ChestPainType.fromCode(assessment.chestPainType.toInt()),
                restingBp = assessment.restingBp.toInt(),
                cholesterol = assessment.cholesterol.toInt(),
                fastingBloodSugarHigh = assessment.fastingBloodSugarHigh,
                restingEcg = com.example.data.model.RestingEcgType.fromCode(assessment.restingEcg.toInt()),
                maxHeartRate = assessment.maxHeartRate.toInt(),
                exerciseAngina = assessment.exerciseAngina,
                oldpeak = assessment.oldpeak,
                stSlope = com.example.data.model.StSlopeType.fromCode(assessment.stSlope.toInt()),
                activeChestPainNow = assessment.urgentSymptomsFlag
            )
        )
        _selectedContributions.value = reconstructed.contributions
        _aiInsightState.value = if (assessment.aiInsight.isNotBlank()) {
            AiInsightState.Success(assessment.aiInsight)
        } else {
            AiInsightState.Idle
        }
    }

    fun submitAssessment(input: AssessmentInput, onSaved: (RiskAssessment) -> Unit) {
        if (_isSaving.value) return
        _isSaving.value = true
        val prediction = HeartRiskModel.predict(input)
        viewModelScope.launch {
            val result = repository.saveAssessment(currentUserId, input, prediction)
            _isSaving.value = false
            result.onSuccess { saved ->
                _selectedAssessment.value = saved
                _selectedContributions.value = prediction.contributions
                _aiInsightState.value = AiInsightState.Idle
                if (input.hasUrgentSymptoms) {
                    _showEmergencyDialog.value = true
                }
                onSaved(saved)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not save assessment."
            }
        }
    }

    fun generateAiInsight(assessment: RiskAssessment) {
        aiJob?.cancel()
        _aiInsightState.value = AiInsightState.Loading
        aiJob = viewModelScope.launch {
            var latestText = ""
            try {
                aiService.streamInsight(assessment).collect { text ->
                    latestText = text
                    _aiInsightState.value = AiInsightState.Streaming(text)
                }
                if (latestText.isNotBlank()) {
                    _aiInsightState.value = AiInsightState.Success(latestText)
                    if (assessment.id.isNotBlank()) {
                        repository.updateAssessmentAiInsight(currentUserId, assessment.id, latestText)
                        _selectedAssessment.value = _selectedAssessment.value?.copy(aiInsight = latestText)
                    }
                } else {
                    _aiInsightState.value = AiInsightState.Error("No explanation returned. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HeartCareVM", "AI insight failed", e)
                _aiInsightState.value = AiInsightState.Error(
                    e.localizedMessage ?: "Unable to generate AI insight right now."
                )
            }
        }
    }

    fun deleteAssessment(assessmentId: String) {
        viewModelScope.launch {
            repository.deleteAssessment(currentUserId, assessmentId)
                .onSuccess { _toastMessage.value = "Assessment deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete assessment." }
        }
    }

    fun addVital(systolic: Int, diastolic: Int, heartRate: Int, note: String, onDone: () -> Unit) {
        if (systolic !in 60..280 || diastolic !in 30..180 || heartRate !in 30..240) {
            _toastMessage.value = "Please enter realistic BP (60–280 / 30–180) and HR (30–240)."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.addVital(currentUserId, systolic, diastolic, heartRate, note)
            _isSaving.value = false
            res.onSuccess {
                _toastMessage.value = "Vital reading logged."
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to log vital."
            }
        }
    }

    fun deleteVital(vitalId: String) {
        viewModelScope.launch {
            repository.deleteVital(currentUserId, vitalId)
                .onSuccess { _toastMessage.value = "Vital reading removed." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to remove vital." }
        }
    }

    fun saveProfile(
        fullName: String,
        dateOfBirthYear: Long,
        gender: GenderOption,
        bloodGroup: String,
        emergencyContactName: String,
        emergencyContactPhone: String,
        physicianName: String,
        existsAlready: Boolean
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.upsertProfile(
                userId = currentUserId,
                fullName = fullName,
                email = initialEmail,
                dateOfBirthYear = dateOfBirthYear,
                gender = gender,
                bloodGroup = bloodGroup,
                emergencyContactName = emergencyContactName,
                emergencyContactPhone = emergencyContactPhone,
                physicianName = physicianName,
                existsAlready = existsAlready
            )
            _isSaving.value = false
            res.onSuccess { _toastMessage.value = "Profile saved securely." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not save profile." }
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.loadSampleRecords(currentUserId)
            _isSaving.value = false
            res.onSuccess { _toastMessage.value = "Loaded 3 sample assessments & 4 vital logs." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not load sample data." }
        }
    }
}
