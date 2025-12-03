package com.tecsup.coursemaster.repository

import com.tecsup.coursemaster.model.Course
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed class FirestoreResult<out T> {
    data class Success<T>(val data: T) : FirestoreResult<T>()
    data class Error(val message: String) : FirestoreResult<Nothing>()
    data object Loading : FirestoreResult<Nothing>()
}


@Singleton
class CourseRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val coursesCollection = firestore.collection("courses")

    fun getCoursesRealtime(userId: String): Flow<FirestoreResult<List<Course>>> = callbackFlow {
        trySend(FirestoreResult.Loading)

        var listenerRegistration: ListenerRegistration? = null

        try {
            listenerRegistration = coursesCollection
                .whereEqualTo("userId", userId)
                .orderBy("nombre", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(FirestoreResult.Error(error.message ?: "Error al obtener cursos"))
                        return@addSnapshotListener
                    }

                    val courses = snapshot?.documents?.mapNotNull { doc ->
                        doc.data?.let { data ->
                            Course.fromMap(doc.id, data)
                        }
                    } ?: emptyList()

                    trySend(FirestoreResult.Success(courses))
                }
        } catch (e: Exception) {
            trySend(FirestoreResult.Error(e.message ?: "Error desconocido"))
        }

        awaitClose {
            listenerRegistration?.remove()
        }
    }

    suspend fun createCourse(course: Course): FirestoreResult<String> {
        return try {
            val documentRef = coursesCollection.add(course.toMap()).await()
            FirestoreResult.Success(documentRef.id)
        } catch (e: Exception) {
            FirestoreResult.Error(e.message ?: "Error al crear el curso")
        }
    }


    suspend fun updateCourse(course: Course): FirestoreResult<Unit> {
        return try {
            coursesCollection.document(course.id).update(course.toMap()).await()
            FirestoreResult.Success(Unit)
        } catch (e: Exception) {
            FirestoreResult.Error(e.message ?: "Error al actualizar el curso")
        }
    }

    suspend fun deleteCourse(courseId: String): FirestoreResult<Unit> {
        return try {
            coursesCollection.document(courseId).delete().await()
            FirestoreResult.Success(Unit)
        } catch (e: Exception) {
            FirestoreResult.Error(e.message ?: "Error al eliminar el curso")
        }
    }

    suspend fun getCourseById(courseId: String): FirestoreResult<Course> {
        return try {
            val document = coursesCollection.document(courseId).get().await()
            document.data?.let { data ->
                FirestoreResult.Success(Course.fromMap(document.id, data))
            } ?: FirestoreResult.Error("Curso no encontrado")
        } catch (e: Exception) {
            FirestoreResult.Error(e.message ?: "Error al obtener el curso")
        }
    }
}