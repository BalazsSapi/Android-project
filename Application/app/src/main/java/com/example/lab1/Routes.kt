package com.example.lab1

import kotlinx.serialization.Serializable

// [Navigation 1] Típusbiztos útvonalak: argumentum nélküli képernyő = object, argumentumos = data class. A
//     @Serializable-ből generálódik az útvonal.
@Serializable
object Login

// [Navigation 2] A regisztráció útvonala.
@Serializable
object Register

// [Navigation 3] A jelszó-visszaállítás útvonala.
@Serializable
object ResetPassword

// [Navigation 4] A Home útvonala (a MainGraph kezdő képernyője).
@Serializable
object Home

// [Navigation 5] A Profile útvonala.
@Serializable
object Profile

// [Navigation 6] A profil szerkesztés útvonala.
@Serializable
object EditProfile

// [Navigation 7] A habit létrehozás útvonala.
@Serializable
object AddHabit

// [Navigation 8] A schedule létrehozás útvonala.
@Serializable
object CreateSchedule

// [Schedule Details 2] Típusbiztos útvonal argumentummal: a data class mezője lesz az útvonal paramétere.
/** Egy schedule részletei (GET /schedule/{id}) */
@Serializable
data class ScheduleDetails(val scheduleId: Long)

// [Edit Schedule 2] Típusbiztos útvonal a szerkesztő képernyőhöz.
/** Egy schedule szerkesztése (PATCH /schedule/{id}) */
@Serializable
data class EditSchedule(val scheduleId: Long)

// [Navigation 9] A belépés utáni képernyők beágyazott gráfja: egyben törölhető a back stack-ből
//     kijelentkezéskor.
/** A bejelentkezés utáni képernyők csoportja. */
@Serializable
object MainGraph
