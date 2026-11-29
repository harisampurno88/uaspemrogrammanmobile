package com.example.uaspemrogrammanmobile.data.repository

import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.data.remote.ImgbbApiService
import com.example.uaspemrogrammanmobile.utils.Resource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

class PlantRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val plantsCollection = firestore.collection("plants")
    private val imgbbService = ImgbbApiService.create()

    // GANTI DENGAN API KEY IMGBB ANDA
    private val imgbbApiKey = "e057d3b9be5faf259cab48f38a6b56cb"

    // 1. Upload Foto ke ImgBB
    suspend fun uploadPhotoToImgbb(imageFile: File): Resource<String> {
        return try {
            val requestFile = imageFile.asRequestBody("image/*".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("image", imageFile.name, requestFile)
            val response = imgbbService.uploadImage(imgbbApiKey, body)

            if (response.isSuccessful && response.body()?.success == true) {
                val imageUrl = response.body()!!.data.url
                Resource.Success(imageUrl)
            } else {
                Resource.Error("Gagal upload foto ke ImgBB (Kode: ${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Koneksi gagal saat upload foto: ${e.localizedMessage}")
        }
    }

    // 2. CREATE: Tambah Data Pohon ke Firestore
    suspend fun addPlant(plant: Plant): Resource<Boolean> {
        return try {
            val docRef = plantsCollection.document()
            val plantWithId = plant.copy(id = docRef.id)
            docRef.set(plantWithId).await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error("Gagal menyimpan data: ${e.localizedMessage}")
        }
    }

    // 3. READ: Ambil Seluruh Data Pohon
    suspend fun getAllPlants(): Resource<List<Plant>> {
        return try {
            val snapshot = plantsCollection
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            val list = snapshot.toObjects(Plant::class.java)
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error("Gagal memuat data pohon: ${e.localizedMessage}")
        }
    }

    // 4. UPDATE: Perbarui Data Pohon
    suspend fun updatePlant(plant: Plant): Resource<Boolean> {
        return try {
            plantsCollection.document(plant.id).set(plant).await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error("Gagal memperbarui data: ${e.localizedMessage}")
        }
    }

    // 5. DELETE: Hapus Data Pohon
    suspend fun deletePlant(plantId: String): Resource<Boolean> {
        return try {
            plantsCollection.document(plantId).delete().await()
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error("Gagal menghapus data: ${e.localizedMessage}")
        }
    }
}