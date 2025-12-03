package com.tecsup.coursemaster.model

data class Course(
    val id: String = "",
    val nombre: String = "",
    val categoria: String = "",
    val duracion: Int = 0,
    val estado: String = "Activo",
    val userId: String = ""
) {
    /**
     * Convierte el objeto Course a un Map para guardar en Firestore.
     */
    fun toMap(): Map<String, Any> {
        return mapOf(
            "nombre" to nombre,
            "categoria" to categoria,
            "duracion" to duracion,
            "estado" to estado,
            "userId" to userId
        )
    }

    companion object {
        fun fromMap(id: String, map: Map<String, Any>): Course {
            return Course(
                id = id,
                nombre = map["nombre"] as? String ?: "",
                categoria = map["categoria"] as? String ?: "",
                duracion = (map["duracion"] as? Long)?.toInt() ?: 0,
                estado = map["estado"] as? String ?: "Activo",
                userId = map["userId"] as? String ?: ""
            )
        }
    }
}

/**
 * Lista de categorías disponibles para los cursos.
 */
val categoriasCurso = listOf(
    "Programación",
    "Diseño",
    "Marketing",
    "Negocios",
    "Idiomas",
    "Música",
    "Fotografía",
    "Desarrollo Personal",
    "Ciencias",
    "Otros"
)

/**
 * Lista de estados disponibles para los cursos.
 */
val estadosCurso = listOf(
    "Activo",
    "Inactivo",
    "En Progreso",
    "Completado",
    "Pausado"
)