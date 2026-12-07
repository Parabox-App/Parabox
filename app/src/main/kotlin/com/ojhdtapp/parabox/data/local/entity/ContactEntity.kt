package com.ojhdtapp.parabox.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

@Entity(
    tableName = "contact_entity",
    indices = [
        Index(value = ["pkg", "connectionId", "uid"]),
    ],
)
data class ContactEntity(
    val name: String?,
    val avatar: ParaboxResourceInfo,
    val pkg: String,
    val uid: String,
    val connectionId: Long,
    val isFriend: Boolean = false,
    @PrimaryKey(autoGenerate = true) val contactId: Long = 0,
){
    fun toContact(): Contact{
        val displayAvatar = ExtensionResourceUri.resolveDisplayAvatarInfo(
            avatar = avatar,
            pkg = pkg,
            extensionId = connectionId,
            uid = uid,
            isChat = false,
        )
        return Contact(
            name, displayAvatar, pkg, uid, connectionId, isFriend, contactId
        )
    }
}

@Entity
data class ContactBasicInfoUpdate(
    @ColumnInfo(name = "contactId")
    val contactId: Long,
    @ColumnInfo(name = "name")
    val name: String?,
    @ColumnInfo(name = "avatar")
    val avatar: ParaboxResourceInfo,
)

@Entity
data class ContactFriendSyncUpdate(
    @ColumnInfo(name = "contactId")
    val contactId: Long,
    @ColumnInfo(name = "name")
    val name: String?,
    @ColumnInfo(name = "avatar")
    val avatar: ParaboxResourceInfo,
    @ColumnInfo(name = "isFriend")
    val isFriend: Boolean,
)

@Entity
data class ContactFriendStatusUpdate(
    @ColumnInfo(name = "contactId")
    val contactId: Long,
    @ColumnInfo(name = "isFriend")
    val isFriend: Boolean,
)