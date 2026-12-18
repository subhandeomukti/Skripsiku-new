package com.example.data.firebase

import com.google.firebase.firestore.FirebaseFirestoreException

fun readableFirestoreMessage(error: Throwable, fallback: String): String {
    val fsErr = error as? FirebaseFirestoreException
    return when (fsErr?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Izin akses ditolak. Pastikan Anda masuk dengan akun Google yang benar."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Koneksi cloud sementara tidak tersedia. Coba beberapa saat lagi."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "Data tidak ditemukan di cloud."
        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "Operasi membutuhkan indeks atau prasyarat database."
        else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
    }
}
