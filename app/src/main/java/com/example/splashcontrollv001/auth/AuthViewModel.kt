package com.example.splashcontrollv001.auth

import androidx.lifecycle.ViewModel

class AuthViewModel : ViewModel() {

    val currentUser get() = AuthRepository.currentUser

    suspend fun register(name: String, email: String, password: String) =
        AuthRepository.register(name, email, password)

    suspend fun verifyEmail(email: String, code: String) =
        AuthRepository.verifyEmail(email)

    suspend fun resendEmailCode(email: String) =
        AuthRepository.resendEmailVerification()

    suspend fun login(email: String, password: String) =
        AuthRepository.login(email, password)

    suspend fun verifyMfaLogin(code: String) =
        AuthRepository.verifyMfaLogin(code)

    suspend fun requestPasswordReset(email: String) =
        AuthRepository.requestPasswordReset(email)

    fun resetPassword(email: String, code: String, newPassword: String) =
        AuthRepository.AuthResult.Error("Use the link sent by email to reset your password.")

    suspend fun changePassword(current: String, newPass: String) =
        AuthRepository.changePassword(current, newPass)

    suspend fun createAthlete(
        name: String,
        email: String,
        temporaryPassword: String,
        birthDate: String = "",
        height: String = "",
        weight: String = "",
        bpm: String = "",
        gender: String = "",
        goals: List<Map<String, String>> = emptyList(),
        raceFreestyle: List<AuthRepository.PerformanceEntry> = emptyList(),
        trainingFreestyle: List<AuthRepository.PerformanceEntry> = emptyList(),
        raceBackstroke: List<AuthRepository.PerformanceEntry> = emptyList(),
        trainingBackstroke: List<AuthRepository.PerformanceEntry> = emptyList(),
        raceBreaststroke: List<AuthRepository.PerformanceEntry> = emptyList(),
        trainingBreaststroke: List<AuthRepository.PerformanceEntry> = emptyList(),
        raceButterfly: List<AuthRepository.PerformanceEntry> = emptyList(),
        trainingButterfly: List<AuthRepository.PerformanceEntry> = emptyList(),
        raceMedley: List<AuthRepository.PerformanceEntry> = emptyList(),
        trainingMedley: List<AuthRepository.PerformanceEntry> = emptyList(),
        photoBase64: String = ""
    ) = AuthRepository.createAthlete(
        name = name,
        email = email,
        temporaryPassword = temporaryPassword,
        birthDate = birthDate,
        height = height,
        weight = weight,
        bpm = bpm,
        gender = gender,
        goals = goals,
        raceFreestyle = raceFreestyle,
        trainingFreestyle = trainingFreestyle,
        raceBackstroke = raceBackstroke,
        trainingBackstroke = trainingBackstroke,
        raceBreaststroke = raceBreaststroke,
        trainingBreaststroke = trainingBreaststroke,
        raceButterfly = raceButterfly,
        trainingButterfly = trainingButterfly,
        raceMedley = raceMedley,
        trainingMedley = trainingMedley,
        photoBase64 = photoBase64
    )

    suspend fun createTrainingGroup(group: AuthRepository.TrainingGroup) =
        AuthRepository.createTrainingGroup(group)

    suspend fun getMyGroups() =
        AuthRepository.getMyGroups()

    suspend fun deleteTrainingGroup(groupId: String) =
        AuthRepository.deleteTrainingGroup(groupId)

    suspend fun getMyAthletes() =
        AuthRepository.getMyAthletes()

    suspend fun archiveAthlete(athleteId: String) = AuthRepository.archiveAthlete(athleteId)

    suspend fun mergeAthleteTimes(sourceId: String, targetId: String) =
        AuthRepository.mergeAthleteTimes(sourceId, targetId)

    suspend fun updateGroupAthletes(groupId: String, athleteIds: List<String>) =
        AuthRepository.updateGroupAthletes(groupId, athleteIds)

    suspend fun updateAthleteInfo(
        athleteId: String,
        name: String,
        birthDate: String,
        height: String,
        weight: String,
        bpm: String,
        gender: String,
        mainStyle: String,
        photoBase64: String? = null
    ) = AuthRepository.updateAthleteInfo(athleteId, name, birthDate, height, weight, bpm, gender, mainStyle, photoBase64)

    suspend fun saveTrainingTime(
        athleteIds: List<String>,
        style: String,
        distance: String,
        time: String,
        date: String? = null,
        title: String = "",
        comment: String = "",
        laps: List<String> = emptyList(),
        onRecordsSaved: ((Set<String>) -> Unit)? = null
    ) = AuthRepository.saveTrainingTime(athleteIds, style, distance, time, date, title, comment, laps, onRecordsSaved)

    suspend fun saveRaceTime(
        athleteId: String,
        style: String,
        distance: String,
        time: String,
        title: String = "",
        comment: String = ""
    ) = AuthRepository.saveRaceTime(athleteId, style, distance, time, title, comment)

    suspend fun addAthleteGoal(
        athleteId: String,
        style: String,
        distance: String,
        time: String
    ) = AuthRepository.addAthleteGoal(athleteId, style, distance, time)

    suspend fun saveTimerTrainingSession(session: AuthRepository.TimerTrainingSession) =
        AuthRepository.saveTimerTrainingSession(session)

    suspend fun getRecentTimerTrainingSessions() =
        AuthRepository.getRecentTimerTrainingSessions()

    suspend fun getGroupTimerTrainingSessions(groupId: String) =
        AuthRepository.getGroupTimerTrainingSessions(groupId)

    suspend fun deleteTimerTrainingSession(session: AuthRepository.TimerTrainingSession, removeFromAthletes: Boolean) =
        AuthRepository.deleteTimerTrainingSession(session, removeFromAthletes)

    suspend fun updateCoachPhoto(photoBase64: String) =
        AuthRepository.updateCoachPhoto(photoBase64)

    suspend fun importHtmlTimes(html: String, asRaceTimes: Boolean = false, createMissingAthletes: Boolean = true) =
        AuthRepository.importHtmlTimes(html, asRaceTimes, createMissingAthletes)

    suspend fun initMfaSetup() =
        AuthRepository.initMfaSetup()

    suspend fun enableMfa(code: String) =
        AuthRepository.enableMfa(code)

    suspend fun disableMfa() =
        AuthRepository.disableMfa()

    suspend fun deleteTrainingEntry(athleteId: String, style: String, distance: String) =
        AuthRepository.deleteTrainingEntry(athleteId, style, distance)

    suspend fun editTrainingEntry(athleteId: String, style: String, distance: String, newTime: String, title: String? = null, comment: String? = null, race: Boolean = false, originalEntry: AuthRepository.PerformanceEntry? = null) =
        AuthRepository.editTrainingEntry(athleteId, style, distance, newTime, title, comment, race, originalEntry)

    suspend fun deleteHistoryEntry(athleteId: String, entry: AuthRepository.TrainingHistoryEntry) =
        AuthRepository.deleteHistoryEntry(athleteId, entry)

    suspend fun editHistoryEntry(athleteId: String, oldEntry: AuthRepository.TrainingHistoryEntry, newTime: String, title: String? = null, comment: String? = null) =
        AuthRepository.editHistoryEntry(athleteId, oldEntry, newTime, title, comment)

    suspend fun deactivateAccount() =
        AuthRepository.deactivateAccount()

    fun logout() =
        AuthRepository.logout()
}
