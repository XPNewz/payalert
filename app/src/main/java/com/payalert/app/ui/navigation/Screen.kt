package com.payalert.app.ui.navigation

sealed class Screen(val route: String) {
    object Intro : Screen("intro")
    object Login : Screen("login")
    object Register : Screen("register")
    object ForgotPassword : Screen("forgot_password")
    object Profile : Screen("profile")
    object NotificationSettings : Screen("notification_settings")

    object Home : Screen("home")
    object Requests : Screen("requests?filter={filter}") {
        fun createRoute(filter: String = "ALL") = "requests?filter=$filter"
    }
    object Groups : Screen("groups")
    object History : Screen("history")
    object Dashboard : Screen("dashboard/{groupId}") {
        fun createRoute(groupId: String) = "dashboard/$groupId"
    }

    object CreateGroup : Screen("create_group")
    object JoinGroup : Screen("join_group")
    object GroupMembers : Screen("group_members/{groupId}") {
        fun createRoute(groupId: String) = "group_members/$groupId"
    }

    object ScanQr : Screen("scan_qr/{groupId}") {
        fun createRoute(groupId: String) = "scan_qr/$groupId"
    }

    object CreateRequestForm : Screen("create_request_form/{groupId}?upiId={upiId}&name={name}&amount={amount}&note={note}") {
        fun createRoute(
            groupId: String,
            upiId: String = "",
            name: String = "",
            amount: String = "",
            note: String = ""
        ) = "create_request_form/$groupId?upiId=$upiId&name=$name&amount=$amount&note=$note"
    }

    object SelectPayer : Screen("select_payer/{groupId}") {
        fun createRoute(groupId: String) = "select_payer/$groupId"
    }

    object ConfirmRequest : Screen("confirm_request/{groupId}") {
        fun createRoute(groupId: String) = "confirm_request/$groupId"
    }

    object RequestSuccess : Screen("request_success/{requestId}") {
        fun createRoute(requestId: String) = "request_success/$requestId"
    }

    object PayerPayment : Screen("payer_payment/{requestId}") {
        fun createRoute(requestId: String) = "payer_payment/$requestId"
    }

    object UploadProof : Screen("upload_proof/{requestId}") {
        fun createRoute(requestId: String) = "upload_proof/$requestId"
    }

    object ProofDetail : Screen("proof_detail/{requestId}") {
        fun createRoute(requestId: String) = "proof_detail/$requestId"
    }

    object RequestDetail : Screen("request_detail/{requestId}") {
        fun createRoute(requestId: String) = "request_detail/$requestId"
    }
}
