package com.example.storagelab

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask10Binding
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class Task10Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask10Binding
    private val dao by lazy { AppDb.get(this).students() }
    private val courseDao by lazy { AppDb.get(this).courses() }
    private val searchQuery = MutableStateFlow("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask10Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Modification C: Live search + automatic Flow list updates
        b.etSearch.doAfterTextChanged { text ->
            searchQuery.value = text?.toString().orEmpty()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                searchQuery
                    .flatMapLatest { term ->
                        if (term.isBlank()) dao.all() else dao.search(term)
                    }
                    .collect { list ->
                        b.tvOutput.text = if (list.isEmpty()) {
                            "(no students)"
                        } else {
                            list.joinToString("\n") { "${it.id} | ${it.name} | ${it.email}" }
                        }
                    }
            }
        }

        // Step 4: Student CRUD
        b.btnInsert.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            if (name.isBlank()) return@setOnClickListener
            lifecycleScope.launch {
                dao.insert(Student(name = name, email = email))
            }
        }

        b.btnUpdate.setOnClickListener {
            val id = b.etId.text.toString().toIntOrNull() ?: return@setOnClickListener
            lifecycleScope.launch {
                dao.update(Student(id, b.etName.text.toString(), b.etEmail.text.toString()))
            }
        }

        b.btnDelete.setOnClickListener {
            val id = b.etId.text.toString().toIntOrNull() ?: return@setOnClickListener
            lifecycleScope.launch {
                dao.delete(Student(id, "", ""))
            }
        }

        // Investigation 3: Demonstrates main-thread block protection
        b.btnCountMain.setOnClickListener {
            try {
                Toast.makeText(this, "${dao.countNow()}", Toast.LENGTH_SHORT).show()
            } catch (e: IllegalStateException) {
                Toast.makeText(this, "Blocked on main thread! (${e.javaClass.simpleName})", Toast.LENGTH_LONG).show()
            }
        }

        // Make phase: Course Manager automatic Flow list
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                courseDao.allCourses().collect { courses ->
                    b.tvCourses.text = if (courses.isEmpty()) {
                        "(no courses)"
                    } else {
                        courses.joinToString("\n") {
                            "${it.code} | ${it.title} (${it.credit} cr) - ${it.lecturer ?: "TBA"}"
                        }
                    }
                }
            }
        }

        b.btnAddCourse.setOnClickListener {
            val code = b.etCourseCode.text.toString().trim().uppercase()
            val title = b.etCourseTitle.text.toString().trim()
            val credit = b.etCourseCredit.text.toString().toIntOrNull() ?: 3
            if (code.isBlank() || title.isBlank()) return@setOnClickListener
            lifecycleScope.launch {
                courseDao.add(Course(code = code, title = title, credit = credit, lecturer = "Dr. Aina"))
            }
        }

        b.btnDelCourse.setOnClickListener {
            val code = b.etCourseCode.text.toString().trim().uppercase()
            if (code.isBlank()) return@setOnClickListener
            lifecycleScope.launch {
                courseDao.delete(Course(code = code, title = "", credit = 0))
            }
        }
    }
}