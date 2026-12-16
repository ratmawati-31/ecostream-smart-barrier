package id.polbeng.ecostream.ui.barrier

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import id.polbeng.ecostream.R
import id.polbeng.ecostream.databinding.ActivityBarrierListBinding

class BarrierListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBarrierListBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBarrierListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        // Edge-to-edge (targetSdk 35+): beri ruang status bar & navigation bar
        // biar judul tidak tertutup jam dan label bottom nav tidak terpotong.
        ViewCompat.setOnApplyWindowInsetsListener(binding.toolbar) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, top, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNav) { v, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, bottom)
            insets
        }

        val navHost =
            supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
        val navController = navHost.navController
        val appBarConfig = androidx.navigation.ui.AppBarConfiguration(
            setOf(
                R.id.barrierListFragment,
                R.id.alertFragment,
                R.id.detailFragment,
                R.id.aboutFragment
            )
        )
        binding.toolbar.setupWithNavController(navController, appBarConfig)
        binding.bottomNav.setupWithNavController(navController)
        binding.toolbar.setNavigationOnClickListener { navController.navigateUp() }
    }
}
