package com.example.graygallery

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.io.File
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread

data class SnackbarMessage(
    val id: Long,
    val text: String,
)

class AppViewModel : ViewModel() {
    private val _images = MutableLiveData<List<Uri>>(emptyList())
    val images: LiveData<List<Uri>> = _images

    private val notificationId = AtomicLong()
    private val _notificationText = MutableLiveData<SnackbarMessage?>()
    val notificationText: LiveData<SnackbarMessage?> = _notificationText

    fun createImageUri(context: Context): Uri? {
        return runCatching {
            val imageFile = createImageFile(context)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
        }.onFailure {
            showNotification("Failed to create image file")
        }.getOrNull()
    }

    fun addTakenPicture(uri: Uri) {
        addImage(uri)
        showNotification("Picture saved")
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
            showNotification("Selected picture saved")
        }.onFailure {
            showNotification("Failed to save selected picture")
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
                postNotification("Random image saved")
            }.onFailure {
                postNotification("Failed to save random image")
            }
        }
    }

    fun clearFile(context: Context) {
        val files = imageDirectory(context).listFiles().orEmpty()
        _images.value = emptyList()

        thread {
            runCatching {
                files.forEach { file ->
                    if (file.exists()) {
                        file.delete()
                    }
                }
            }.onSuccess {
                postNotification("Images cleared")
            }.onFailure {
                postNotification("Failed to clear images")
            }
        }
    }

    fun clearNotification(id: Long) {
        if (_notificationText.value?.id == id) {
            _notificationText.value = null
        }
    }

    private fun addImage(uri: Uri) {
        _images.value = _images.value.orEmpty() + uri
    }

    private fun addImageFromBackground(uri: Uri) {
        _images.postValue(_images.value.orEmpty() + uri)
    }

    private fun showNotification(text: String) {
        _notificationText.value = SnackbarMessage(
            id = notificationId.incrementAndGet(),
            text = text,
        )
    }

    private fun postNotification(text: String) {
        _notificationText.postValue(
            SnackbarMessage(
                id = notificationId.incrementAndGet(),
                text = text,
            )
        )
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
