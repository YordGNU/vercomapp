package com.geniumsoft.vercom.ui.features.login

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.geniumsoft.vercom.MainActivity
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.data.local.AppDatabase
import com.geniumsoft.vercom.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {

    private lateinit var loginViewModel: LoginViewModel
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val db = AppDatabase.getInstance(requireContext())
        val prefs = PreferencesHelper(requireContext())

        loginViewModel = ViewModelProvider(
            this,
            LoginViewModelFactory(
                db.usuarioDao(),
                db.sesionDao(),
                prefs
            )
        )[LoginViewModel::class.java]

        setupListeners()
        setupObservers()
    }

    private fun setupListeners() {
        val afterTextChangedListener = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                loginViewModel.loginDataChanged(
                    binding.username.text.toString(),
                    binding.password.text.toString()
                )
            }
        }

        binding.username.addTextChangedListener(afterTextChangedListener)
        binding.password.addTextChangedListener(afterTextChangedListener)
        
        binding.password.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                performLogin()
            }
            false
        }

        binding.login.setOnClickListener {
            performLogin()
        }
    }

    private fun performLogin() {
        binding.loading.visibility = View.VISIBLE
        loginViewModel.login(
            binding.username.text.toString(),
            binding.password.text.toString()
        )
    }

    private fun setupObservers() {
        loginViewModel.loginFormState.observe(viewLifecycleOwner) { loginFormState ->
            if (loginFormState == null) return@observe
            binding.login.isEnabled = loginFormState.isDataValid
            loginFormState.usernameError?.let { binding.username.error = getString(it) }
            loginFormState.passwordError?.let { binding.password.error = getString(it) }
        }

        loginViewModel.loginResult.observe(viewLifecycleOwner) { loginResult ->
            loginResult ?: return@observe
            binding.loading.visibility = View.GONE
            loginResult.error?.let { showLoginFailed(it) }
            loginResult.success?.let { updateUiWithUser(it) }
        }
    }

    private fun updateUiWithUser(model: LoggedInUserView) {
        val intent = Intent(requireContext(), MainActivity::class.java)
        startActivity(intent)
        requireActivity().finish()
    }

    private fun showLoginFailed(@StringRes errorString: Int) {
        Toast.makeText(requireContext().applicationContext, errorString, Toast.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
