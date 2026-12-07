package com.example.storagelab

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "courses")
data class Course(
    @PrimaryKey val code: String,
    val title: String,
    val credit: Int,
    val lecturer: String? = null // Added in MIGRATION_1_2
)

@Dao
interface CourseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(course: Course)

    @Delete
    suspend fun delete(course: Course)

    @Query("SELECT * FROM courses WHERE credit = :credit ORDER BY code ASC")
    fun byCredit(credit: Int): Flow<List<Course>>

    @Query("SELECT * FROM courses ORDER BY code ASC")
    fun allCourses(): Flow<List<Course>>
}