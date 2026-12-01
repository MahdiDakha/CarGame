package com.example.cargame

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Toast
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.appcompat.widget.SwitchCompat

class MainActivity : AppCompatActivity() {
    private lateinit var roadView: View
    private lateinit var moveObstacleTask: Runnable
    private var gameOver = false
    private var gameStarted = false
    private var settingsOpen = false
    private val gamePrefs by lazy {
        getSharedPreferences("game_settings", MODE_PRIVATE)
    }

    @Suppress("DEPRECATION")
    private fun vibrateOnCrash() {
        if (!gamePrefs.getBoolean("vibration_enabled", true)) return
        // checking device version
        val vibrator: Vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                getSystemService(VIBRATOR_SERVICE) as Vibrator // for older versions
            }

        if (!vibrator.hasVibrator()) return // check if the device have vibrator "not all devices have one"

        // if the device using a modern android version we will use the modern API
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(
                    180L,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } else {
            vibrator.vibrate(180L)
        }
    }

    // define Obstacle
    private data class Obstacle(
        val lane: Int,
        var row: Int,
        val view: TextView
    )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
                        or WindowInsetsCompat.Type.displayCutout()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        val lanes = arrayOf(
            findViewById<FrameLayout>(R.id.main_LAY_lane0),
            findViewById<FrameLayout>(R.id.main_LAY_lane1),
            findViewById<FrameLayout>(R.id.main_LAY_lane2)
        )
        val car = findViewById<AppCompatImageView>(R.id.main_IMG_car)
        var currentLane = 1 // the middle lane


        fun moveCar(direction: Int) {
            //direction expected to be 1 or -1 to move left and right
            val nextLane = (currentLane + direction).coerceIn(0, lanes.lastIndex)


            if (nextLane == currentLane) return

            (car.parent as ViewGroup).removeView(car) // removing the car from the current parent
            lanes[nextLane].addView(car) // adding the car to the new view

            currentLane = nextLane // update the current lane
        }

        roadView = findViewById(R.id.main_LAY_road) // main road layout

        val cells = Array(3) { laneIndex ->
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            lanes[laneIndex].addView(
                column,
                0,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )

            Array(6) {
                FrameLayout(this).also { cell ->
                    column.addView(
                        cell,
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            0,
                            1f
                        )
                    )
                }
            }
        }

        val obstacles = mutableListOf<Obstacle>()
        var ticksSinceSpawn = 0

        fun placeObstacle(obstacle: Obstacle) {
            // If the obstacle have a parent remove it
            (obstacle.view.parent as? ViewGroup)?.removeView(obstacle.view)
            // Add a new obstacle
            cells[obstacle.lane][obstacle.row].addView(
                obstacle.view,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        }

        // Spawn new obstacle randomly
        fun spawnObstacle(lane: Int = lanes.indices.random()) {
            val rockView = TextView(this).apply {
                text = "🪨"
                textSize = 36f
                contentDescription = "Rock"
            }

            // Always start in row = 0  and lane will be between [0 ,3)
            val rock = Obstacle(lane = lane, row = 0, view = rockView)
            obstacles.add(rock)
            placeObstacle(rock)
        }

        fun resetRoad() {
            // For each rock in obstacle remove view
            for (rock in obstacles) {
                (rock.view.parent as? ViewGroup)?.removeView(rock.view)
            }

            obstacles.clear() // clear the array
            ticksSinceSpawn = 0
            spawnObstacle(lane = 0)
        }

        // At start, we make sure the all is reset
        resetRoad()

        // List contains Hearts views
        val hearts = listOf(
            findViewById<View>(R.id.main_IMG_heart0),
            findViewById<View>(R.id.main_IMG_heart1),
            findViewById<View>(R.id.main_IMG_heart2)
        )

        // Each round only have 3 lives
        var lives = 3

        fun updateHearts() {
            // Update Hearts visibility base on lives count
            hearts.forEachIndexed { index, heart ->
                heart.visibility = if (index < lives) View.VISIBLE else View.INVISIBLE
            }
        }

        val scoreText = findViewById<TextView>(R.id.main_TXT_score)
        var score = 0

        fun updateScore() {
            scoreText.text = "Score: $score"
        }


        val gameOverOverlay = findViewById<View>(R.id.main_LAY_gameOver)
        val finalScoreText = findViewById<TextView>(R.id.main_TXT_finalScore)

        // Restart Button
        findViewById<View>(R.id.main_BTN_restart).setOnClickListener {
            lives = 3
            score = 0
            updateHearts()
            updateScore()

            moveCar(1 - currentLane) // move the car to the center


            resetRoad() // clear the road
            gameOverOverlay.visibility = View.GONE
            gameOver = false
            roadView.postDelayed(moveObstacleTask, 550L) // start the game again
        }

        fun checkCollision() {
            if (!gameStarted || gameOver) return

            val lastRow = cells[currentLane].lastIndex
            // Checking if the rock and the car are in the same cell
            val hitRock = obstacles.firstOrNull { rock ->
                rock.lane == currentLane && rock.row == lastRow
            } ?: return

            obstacles.remove(hitRock)
            (hitRock.view.parent as? ViewGroup)?.removeView(hitRock.view)

            lives--
            updateHearts()
            vibrateOnCrash()

            val message = when (lives) {
                0 -> "Crash! Game over"
                1 -> "Crash! 1 life left"
                else -> "Crash! $lives lives left"
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()

            if (lives == 0) {
                gameOver = true
                roadView.removeCallbacks(moveObstacleTask)
                finalScoreText.text = score.toString()
                gameOverOverlay.visibility = View.VISIBLE
            }
        }

        // The game loop
        moveObstacleTask = object : Runnable {
            override fun run() {
                if (!gameStarted || gameOver) return

                val lastRow = cells[0].lastIndex
                val iterator = obstacles.iterator()

                while (iterator.hasNext()) {
                    val rock = iterator.next()

                    if (rock.row == lastRow) {
                        (rock.view.parent as? ViewGroup)?.removeView(rock.view)
                        iterator.remove()
                        score++
                        updateScore()
                    } else {
                        rock.row++
                        placeObstacle(rock)
                    }
                }

                checkCollision()
                if (gameOver) return

                ticksSinceSpawn++
                if (ticksSinceSpawn == 2) {
                    spawnObstacle()
                    ticksSinceSpawn = 0
                }

                roadView.postDelayed(this, 550L)
            }
        }

        // Start button
        val startButton = findViewById<View>(R.id.main_BTN_start)

        // game start when clicked
        startButton.setOnClickListener {
            gameStarted = true
            startButton.visibility = View.GONE
            roadView.postDelayed(moveObstacleTask, 550L)
        }

        // Move the car to the left
        findViewById<View>(R.id.main_BTN_left).setOnClickListener {
            if (gameStarted && !gameOver && !settingsOpen) {
                moveCar(-1)
                checkCollision()
            }
        }
        // Move the car to right
        findViewById<View>(R.id.main_BTN_right).setOnClickListener {
            if (gameStarted && !gameOver && !settingsOpen) {
                moveCar(1)
                checkCollision()
            }
        }

        findViewById<View>(R.id.main_BTN_settings).setOnClickListener {
            settingsOpen = true
            roadView.removeCallbacks(moveObstacleTask)

            val settingsView = layoutInflater.inflate(R.layout.dialog_settings, null)
            val dialog = AlertDialog.Builder(this)
                .setView(settingsView)
                .create()

            val vibrationSwitch = settingsView.findViewById<SwitchCompat>(
                R.id.settings_SWITCH_vibration
            )

            vibrationSwitch.isChecked = gamePrefs.getBoolean("vibration_enabled", true)
            vibrationSwitch.setOnCheckedChangeListener { _, enabled ->
                gamePrefs.edit().putBoolean("vibration_enabled", enabled).apply()
            }

            settingsView.findViewById<View>(R.id.settings_BTN_back).setOnClickListener {
                dialog.dismiss()
            }

            dialog.setOnDismissListener {
                settingsOpen = false

                if (gameStarted && !gameOver &&
                    lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                ) {
                    roadView.removeCallbacks(moveObstacleTask)
                    roadView.postDelayed(moveObstacleTask, 550L)
                }
            }

            dialog.show()
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

    }

    override fun onStart() {
        super.onStart()

        if (gameStarted && !gameOver && !settingsOpen) {
            roadView.postDelayed(moveObstacleTask, 550L)
        }
    }

    override fun onStop() {
        roadView.removeCallbacks(moveObstacleTask)
        super.onStop()
    }
}


