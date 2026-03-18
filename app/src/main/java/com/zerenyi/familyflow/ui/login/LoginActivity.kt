package com.zerenyi.familyflow.ui.login

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.viewmodel.LoginViewModel
import android.content.Intent
import com.zerenyi.familyflow.MainActivity
import com.google.firebase.auth.FirebaseAuth
import com.zerenyi.familyflow.ui.login.RegisterActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var viewModel: LoginViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        val currentUser = FirebaseAuth.getInstance().currentUser

        if (currentUser != null) {

            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()

        }

        viewModel = ViewModelProvider(this)[LoginViewModel::class.java]

        val email = findViewById<EditText>(R.id.etEmail)
        val password = findViewById<EditText>(R.id.etPassword)
        val loginButton = findViewById<Button>(R.id.btnLogin)

        val registerButton = findViewById<Button>(R.id.btnRegister)

        registerButton.setOnClickListener {

            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)

        }

        loginButton.setOnClickListener {
            viewModel.login(email.text.toString(), password.text.toString())
        }


        viewModel.loginResult.observe(this) { success ->

            if (success) {

                Toast.makeText(this, "Sikeres login", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)

                finish()

            } else {

                Toast.makeText(this, "Hibás adatok", Toast.LENGTH_SHORT).show()

            }
        }
    }
}