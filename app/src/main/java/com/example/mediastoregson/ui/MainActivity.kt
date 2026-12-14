package com.example.mediastoregson.ui

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mediastoregson.R
import com.example.mediastoregson.data.User
import com.example.mediastoregson.data.UserRepository
import com.example.mediastoregson.databinding.ActivityMainBinding
import com.example.mediastoregson.helper.Config
import com.example.mediastoregson.viewmodel.UserViewModel
import com.example.mediastoregson.viewmodel.UserViewModelFactory
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: UserAdapter
    private var selectedUser: User? = null   // null = mode Add, isi = mode Update

    private val viewModel: UserViewModel by viewModels {
        UserViewModelFactory(UserRepository(applicationContext))
    }

    // Export: pilih lokasi simpan user.json
    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(Config.MIME_TYPE)
    ) { uri: Uri? ->
        uri?.let {
            viewModel.exportToUri(it)
            Toast.makeText(this, "Export berhasil!", Toast.LENGTH_SHORT).show()
        }
    }

    // Import: pilih file user.json
    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { showImportDialog(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = UserAdapter(
            onEdit = { user -> startEdit(user) },
            onDelete = { user -> confirmDelete(user) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        viewModel.users.observe(this) { list -> adapter.submitList(list) }

        binding.btnAdd.setOnClickListener { saveUser() }
        binding.btnExport.setOnClickListener { exportLauncher.launch(Config.FILE_NAME) }
        binding.btnImport.setOnClickListener { importLauncher.launch(arrayOf("*/*")) }

        viewModel.loadUsers()
    }

    private fun saveUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Nama dan Email wajib diisi", Toast.LENGTH_SHORT).show()
            return
        }
        val editing = selectedUser
        val user = if (editing != null) editing.copy(name = name, email = email)
        else User(name = name, email = email)
        viewModel.addOrUpdate(user)
        resetForm()
    }

    private fun startEdit(user: User) {
        selectedUser = user
        binding.etId.setText(user.id)
        binding.etName.setText(user.name)
        binding.etEmail.setText(user.email)
        binding.btnAdd.setText(R.string.update)
    }

    private fun resetForm() {
        selectedUser = null
        binding.etId.setText("")
        binding.etName.setText("")
        binding.etEmail.setText("")
        binding.btnAdd.setText(R.string.add)
    }

    private fun confirmDelete(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Data")
            .setMessage("Yakin ingin menghapus user dengan id:\n${user.id}")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya") { _, _ ->
                viewModel.deleteUser(user)
                if (selectedUser?.id == user.id) resetForm()
                Snackbar.make(binding.root, "Data berhasil dihapus", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") { viewModel.undoDelete() }
                    .show()
            }
            .show()
    }

    private fun showImportDialog(uri: Uri) {
        AlertDialog.Builder(this)
            .setTitle("Import Data")
            .setMessage("Pilih metode import:")
            .setNegativeButton("Batal", null)
            .setNeutralButton("Replace") { _, _ ->
                viewModel.importFromUri(uri)
                Toast.makeText(this, "Replace berhasil!", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("Merge") { _, _ ->
                viewModel.mergeImport(uri)
                Toast.makeText(this, "Merge berhasil!", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}