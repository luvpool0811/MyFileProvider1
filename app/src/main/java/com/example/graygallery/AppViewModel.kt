package com.example.graygallery

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.io.File
import java.net.URL
import kotlin.concurrent.thread

class AppViewModel : ViewModel() {
    private val _images = MutableLiveData<List<Uri>>(emptyList())
    val images: LiveData<List<Uri>> = _images

    private val _notificationText = MutableLiveData<String?>()
    val notificationText: LiveData<String?> = _notificationText

    fun createImageUri(context: Context): Uri? {
        return runCatching {
            val imageFile = createImageFile(context)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
        }.onFailure {
            _notificationText.value = "Failed to create image file"
        }.getOrNull()
    }

    fun addTakenPicture(uri: Uri) {
        addImage(uri)
        _notificationText.value = "Picture saved"
    }

    fun saveSelectedPicture(context: Context, uri: Uri) {
        runCatching {
            val imageFile = createImageFile(context)
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Could not open selected image" }
                imageFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(imageFile)
        }.onSuccess { savedUri ->
            addImage(savedUri)
            _notificationText.value = "Selected picture saved"
        }.onFailure {
            _notificationText.value = "Failed to save selected picture"
        }
    }

    fun saveRandomImageFromInternet(context: Context) {
        thread {
            runCatching {
                val imageFile = createImageFile(context)
                URL(RANDOM_IMAGE_URL).openStream().use { input ->
                    imageFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                Uri.fromFile(imageFile)
            }.onSuccess { savedUri ->
                addImageFromBackground(savedUri)
                _notificationText.postValue("Random image saved")
            }.onFailure {
                _notificationText.postValue("Failed to save random image")
            }
        }
    }

    fun clearFile(context: Context) {
        runCatching {
            imageDirectory(context).listFiles()?.forEach { file ->
                file.delete()
            }
        }.onSuccess {
            _images.value = emptyList()
            _notificationText.value = "Images cleared"
        }.onFailure {
            _notificationText.value = "Failed to clear images"
        }
    }

    fun clearNotification() {
        _notificationText.value = null
    }

    private fun addImage(uri: Uri) {
        _images.value = _images.value.orEmpty() + uri
    }

    private fun addImageFromBackground(uri: Uri) {
        _images.postValue(_images.value.orEmpty() + uri)
    }

    private fun createImageFile(context: Context): File {
        val directory = imageDirectory(context)
        val fileName = "image_${System.currentTimeMillis()}.jpg"
        return File(directory, fileName)
    }

    private fun imageDirectory(context: Context): File {
        return File(context.filesDir, IMAGE_DIRECTORY).apply {
            mkdirs()
        }
    }

    private companion object {
        const val IMAGE_DIRECTORY = "images"
        const val RANDOM_IMAGE_URL = "https://picsum.photos/600/400"
    }
}
