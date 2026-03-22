package com.zerenyi.familyflow.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.repository.EventRepository

class EventsViewModel : ViewModel() {

    private val repository = EventRepository()

    val events = MutableLiveData<List<Event>>()

    fun observeEvents() {
        repository.observeEvents {
            events.postValue(it)
        }
    }
}