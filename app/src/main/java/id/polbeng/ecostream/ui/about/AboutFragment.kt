package id.polbeng.ecostream.ui.about

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.gson.Gson
import id.polbeng.ecostream.databinding.FragmentAboutBinding
import id.polbeng.ecostream.model.User
import id.polbeng.ecostream.ui.login.LoginActivity
import id.polbeng.ecostream.util.TokenManager

class AboutFragment : Fragment() {

    private var _binding: FragmentAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val version = runCatching {
            requireContext().packageManager.getPackageInfo(requireContext().packageName, 0).versionName
        }.getOrNull() ?: "1.0"
        binding.tvVersion.text = "Versi $version • DLH Kabupaten Bengkalis"
        binding.tvGithubLink.setOnClickListener {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/yahya-muharja/ecostream-smart-barrier"))
            )
        }
        bindCurrentUser()
        binding.btnLogout.setOnClickListener { logout() }
    }

    private fun bindCurrentUser() {
        val userJson = TokenManager.from(requireContext()).getUserJson()
        val user = runCatching { Gson().fromJson(userJson, User::class.java) }.getOrNull()
        if (user == null) {
            binding.tvUserName.text = "Pengguna"
            binding.tvUserEmail.text = "Sesi tidak tersedia — silakan masuk ulang"
            binding.tvUserRole.text = "—"
            binding.tvUserAvatar.text = "?"
            return
        }
        binding.tvUserName.text = user.full_name
        binding.tvUserEmail.text = user.email
        binding.tvUserRole.text = roleLabel(user.role)
        binding.tvUserAvatar.text = user.full_name
            .split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "?" }
    }

    private fun roleLabel(role: String): String = when (role) {
        "ADMIN_DLH" -> "Administrator DLH"
        "FIELD_OFFICER" -> "Petugas Lapangan"
        else -> role
    }

    private fun logout() {
        TokenManager.from(requireContext()).clear()
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
