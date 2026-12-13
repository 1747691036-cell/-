package com.deskpulse.app.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deskpulse.app.data.db.TodoDao
import com.deskpulse.app.data.model.TodoCategory
import com.deskpulse.app.data.model.TodoItem
import com.deskpulse.app.data.model.TodoPriority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TodoFilter(val label: String) {
    ALL("全部"),
    WORK("工作"),
    READ_LATER("稍后深读"),
    PERSONAL("个人")
}

class TodoViewModel(private val todoDao: TodoDao) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(TodoFilter.ALL)
    val selectedFilter: StateFlow<TodoFilter> = _selectedFilter

    val todos: StateFlow<List<TodoItem>> = combine(
        todoDao.observeAll(),
        _selectedFilter
    ) { items, filter ->
        when (filter) {
            TodoFilter.ALL -> items
            TodoFilter.WORK -> items.filter { it.category == TodoCategory.WORK }
            TodoFilter.READ_LATER -> items.filter { it.category == TodoCategory.READ_LATER }
            TodoFilter.PERSONAL -> items.filter { it.category == TodoCategory.PERSONAL }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectFilter(filter: TodoFilter) {
        _selectedFilter.value = filter
    }

    fun addTodo(
        title: String,
        note: String = "",
        priority: TodoPriority = TodoPriority.MEDIUM,
        category: TodoCategory = TodoCategory.WORK,
        sourceUrl: String? = null
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            todoDao.insert(
                TodoItem(
                    title = clean,
                    note = note.trim(),
                    priority = priority,
                    category = category,
                    sourceUrl = sourceUrl
                )
            )
        }
    }

    fun toggleComplete(item: TodoItem) {
        viewModelScope.launch {
            todoDao.update(
                item.copy(
                    isCompleted = !item.isCompleted,
                    isPinnedFocus = if (!item.isCompleted) false else item.isPinnedFocus
                )
            )
        }
    }

    fun togglePinFocus(item: TodoItem) {
        viewModelScope.launch {
            if (item.isPinnedFocus) {
                todoDao.clearPinnedFocus()
            } else {
                todoDao.clearPinnedFocus()
                todoDao.setPinnedFocus(item.id)
            }
        }
    }

    fun deleteTodo(item: TodoItem) {
        viewModelScope.launch {
            todoDao.delete(item)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            todoDao.deleteCompleted()
        }
    }

    fun persistOrder(reordered: List<TodoItem>) {
        viewModelScope.launch {
            val updated = reordered.mapIndexed { idx, todo -> todo.copy(sortOrder = idx) }
            todoDao.updateAll(updated)
        }
    }

    class Factory(private val todoDao: TodoDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TodoViewModel(todoDao) as T
    }
}
