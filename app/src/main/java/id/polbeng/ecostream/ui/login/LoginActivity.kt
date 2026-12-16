package id.polbeng.ecostream.ui.login

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import id.polbeng.ecostream.databinding.ActivityLoginBinding
import id.polbeng.ecostream.repo.EcoRepository
import id.polbeng.ecostream.ui.barrier.BarrierListActivity
import id.polbeng.ecostream.util.TokenManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager.from(this)
        val repo = EcoRepository(tokenManager)

        if (tokenManager.isLoggedIn()) {
            goToBarriers()
            return
        }

        // ViewModel butuh factory karena punya parameter
        val vm: LoginViewModel by viewModels {
            LoginViewModel.factory(repo, tokenManager)
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email dan password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            vm.login(email, password)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    when (state) {
                        is LoginViewModel.LoginState.Loading -> {
                            binding.btnLogin.visibility = View.GONE
                            binding.pbLoading.visibility = View.VISIBLE
                        }
                        is LoginViewModel.LoginState.Success -> {
                            binding.btnLogin.visibility = View.VISIBLE
                            binding.pbLoading.visibility = View.GONE
                            Toast.makeText(
                                this@LoginActivity,
                                "Selamat datang, ${state.user.full_name}",
                                Toast.LENGTH_SHORT
                            ).show()
                            goToBarriers()
                        }
                        is LoginViewModel.LoginState.Error -> {
                            binding.btnLogin.visibility = View.VISIBLE
                            binding.pbLoading.visibility = View.GONE
                            Toast.makeText(this@LoginActivity, state.message, Toast.LENGTH_LONG).show()
                        }
                        LoginViewModel.LoginState.Idle -> Unit
                    }
                }
            }
        }
    }

    private fun goToBarriers() {
        startActivity(Intent(this, BarrierListActivity::class.java))
        finish()
    }
}
