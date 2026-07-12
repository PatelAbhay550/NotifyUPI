package com.notifyupi.notifyupi.service

import android.os.Parcel
import android.os.Parcelable

data class NotificationPayload(
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(packageName)
        parcel.writeString(title)
        parcel.writeString(text)
        parcel.writeLong(timestamp)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<NotificationPayload> {
        override fun createFromParcel(parcel: Parcel): NotificationPayload {
            return NotificationPayload(parcel)
        }

        override fun newArray(size: Int): Array<NotificationPayload?> {
            return arrayOfNulls(size)
        }
    }
}
