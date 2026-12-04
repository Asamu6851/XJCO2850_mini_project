package com.swjtu.clubserver.util

import com.swjtu.clubserver.model.Activity
import com.swjtu.clubserver.model.Registration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val ICS_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
private val ICS_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

/**
 * Builds a one event .ics file so a student can put the activity in their own
 * calendar. That is how we do "set a reminder" without a push channel - the
 * browser downloads the file and the calendar app owns the reminder.
 */
fun calendarFile(registration: Registration, activity: Activity): String {
    val start = parseTime(activity.startTime) ?: LocalDateTime.now()
    // no end time in the brief, two hours is a reasonable default for a club event
    val end = start.plusHours(2)

    return buildString {
        append("BEGIN:VCALENDAR\r\n")
        append("VERSION:2.0\r\n")
        append("PRODID:-//XJCO2850//Campus Club App//EN\r\n")
        append("CALSCALE:GREGORIAN\r\n")
        append("METHOD:PUBLISH\r\n")
        append("BEGIN:VEVENT\r\n")
        append("UID:${registration.id}@clubapp.local\r\n")
        append("DTSTAMP:${LocalDateTime.now().format(ICS_STAMP)}\r\n")
        append("DTSTART:${start.format(ICS_TIME)}\r\n")
        append("DTEND:${end.format(ICS_TIME)}\r\n")
        append("SUMMARY:${escape(activity.title)}\r\n")
        append("LOCATION:${escape(activity.location)}\r\n")
        append("DESCRIPTION:${escape(activity.description)}\r\n")
        append("END:VEVENT\r\n")
        append("END:VCALENDAR\r\n")
    }
}

/** Commas, semicolons and newlines have to be escaped in an .ics text field. */
private fun escape(text: String): String =
    text.replace("\\", "\\\\")
        .replace("\n", "\\n")
        .replace(",", "\\,")
        .replace(";", "\\;")
