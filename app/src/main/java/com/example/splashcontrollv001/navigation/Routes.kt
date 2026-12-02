package com.example.splashcontrollv001.navigation

object Routes {
    const val TEAM_SHARE = "team_share"
    const val ATHLETE_RECORDS = "athlete_records/{athleteId}?style={style}&meters={meters}"
    fun athleteRecords(id: String) = "athlete_records/${android.net.Uri.encode(id)}"
    fun athleteRecord(id: String, style: String, meters: Int) =
        "${athleteRecords(id)}?style=${android.net.Uri.encode(style)}&meters=$meters"
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val EMAIL_VERIFICATION = "email_verification/{email}/{code}"
    const val FORGOT_PASSWORD = "forgot_password"
    const val MFA_SETUP = "mfa_setup"
    const val MFA_VERIFY = "mfa_verify/{email}"
    const val CHANGE_PASSWORD = "change_password"
    const val CREATE_ATHLETE = "create_athlete"
    const val CREATE_GROUP = "create_group"
    const val ATHLETE_DETAILS = "athlete_details/{athleteId}"
    const val PROFILE = "profile"
    const val HOME = "home"

    fun emailVerification(email: String, code: String) =
        "email_verification/${android.net.Uri.encode(email)}/$code"

    fun mfaVerify(email: String) =
        "mfa_verify/${android.net.Uri.encode(email)}"

    fun athleteDetails(athleteId: String) =
        "athlete_details/${android.net.Uri.encode(athleteId)}"
}
