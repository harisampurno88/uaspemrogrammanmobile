package com.example.uaspemrogrammanmobile.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.data.repository.PlantRepository
import com.example.uaspemrogrammanmobile.utils.Resource
import kotlinx.coroutines.launch
import java.io.File

class PlantViewModel : ViewModel() {

    private val repository = PlantRepository()

    private val _plantsState = MutableLiveData<Resource<List<Plant>>>()
    val plantsState: LiveData<Resource<List<Plant>>> = _plantsState

    private val _actionState = MutableLiveData<Resource<Boolean>>()
    val actionState: LiveData<Resource<Boolean>> = _actionState

    fun fetchAllPlants() {
        _plantsState.value = Resource.Loading
        viewModelScope.launch {
            _plantsState.value = repository.getAllPlants()
        }
    }

    fun savePlantWithPhoto(plant: Plant, photoFile: File?) {
        _actionState.value = Resource.Loading
        viewModelScope.launch {
            if (photoFile != null) {
                when (val uploadResult = repository.uploadPhotoToImgbb(photoFile)) {
                    is Resource.Success -> {
                        val finalPlant = plant.copy(imageUrl = uploadResult.data)
                        _actionState.value = repository.addPlant(finalPlant)
                    }
                    is Resource.Error -> {
                        _actionState.value = Resource.Error(uploadResult.message)
                    }
                    else -> {}
                }
            } else {
                _actionState.value = repository.addPlant(plant)
            }
        }
    }

    fun updatePlantData(plant: Plant, newPhotoFile: File?) {
        _actionState.value = Resource.Loading
        viewModelScope.launch {
            if (newPhotoFile != null) {
                when (val uploadResult = repository.uploadPhotoToImgbb(newPhotoFile)) {
                    is Resource.Success -> {
                        val updatedPlant = plant.copy(imageUrl = uploadResult.data)
                        _actionState.value = repository.updatePlant(updatedPlant)
                    }
                    is Resource.Error -> {
                        _actionState.value = Resource.Error(uploadResult.message)
                    }
                    else -> {}
                }
            } else {
                _actionState.value = repository.updatePlant(plant)
            }
        }
    }

    fun deletePlantData(plantId: String) {
        _actionState.value = Resource.Loading
        viewModelScope.launch {
            _actionState.value = repository.deletePlant(plantId)
        }
    }
}