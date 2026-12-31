package com.mohatamim.smsbridge.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "filter_rules",
    indices = [
        Index(value = ["priority"]),
        Index(value = ["enabled"])
    ]
)
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val enabled: Boolean = true,
    val priority: Int = 100,
    val combinator: String = "AND",
    val action: String = "ALLOW",
    @ColumnInfo(name = "conditions_json")
    val conditionsJson: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
