package com.zerenyi.familyflow.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.zerenyi.familyflow.repository.EventRepository
import com.zerenyi.familyflow.model.Event

class EventsViewModel : ViewModel() {

    private val repository = EventRepository()

    val events = MutableLiveData<List<Event>>()

    fun loadEvents() {
        repository.getEvents {
            events.postValue(it)
        }
    }
}