package com.ojhdtapp.parabox.data.local

import android.os.Bundle
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ojhdtapp.parabox.data.local.entity.ConnectionInfoEntity
import com.ojhdtapp.parabox.data.local.entity.ConnectionInfoExtraUpdate
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtensionInfoDao {
    @Query("""
        SELECT EXISTS(SELECT 1 FROM connection_info_entity)
            OR EXISTS(SELECT 1 FROM chat_entity)
            OR EXISTS(SELECT 1 FROM contact_entity)
            OR EXISTS(SELECT 1 FROM message_entity)
            OR EXISTS(SELECT 1 FROM automation_rule_entity)
    """)
    suspend fun hasUserData(): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertConnectionInfo(connectionInfo: ConnectionInfoEntity): Long

    @Query("DELETE FROM connection_info_entity WHERE connectionId = :connectionId")
    fun deleteConnectionInfoById(connectionId: Long): Int

    @Query("DELETE FROM connection_info_entity WHERE pkg = :pkg")
    fun deleteConnectionInfoByPackageName(pkg: String): Int

    @Query("SELECT * FROM connection_info_entity")
    fun getConnectionInfoList() : Flow<List<ConnectionInfoEntity>>

    @Query("SELECT * FROM connection_info_entity WHERE connectionId = :connectionId LIMIT 1")
    fun getConnectionInfoById(connectionId: Long): ConnectionInfoEntity?

    @Update(entity = ConnectionInfoEntity::class)
    fun updateConnectionInfoExtra(obj: ConnectionInfoExtraUpdate): Int
}