package com.example.studymate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studymate.ui.screens.CreateGroupScreen
import com.example.studymate.ui.screens.CreateSubjectScreen
import com.example.studymate.ui.screens.CreateTaskScreen
import com.example.studymate.ui.screens.CreateTaskSubjectScreen
import com.example.studymate.ui.screens.SignInScreen
import com.example.studymate.ui.screens.SignUpScreen
import com.example.studymate.ui.theme.StudyMateTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UseCaseUiSystemTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun uc01_registrationScreen_requiresEmail() {
        composeRule.setContent {
            StudyMateTheme { SignUpScreen() }
        }

        composeRule.onNodeWithText("Sign up").performClick()
        composeRule.onNodeWithText("Please enter your email address.")
            .assertIsDisplayed()
    }

    @Test
    fun uc02_loginScreen_requiresEmail() {
        composeRule.setContent {
            StudyMateTheme { SignInScreen() }
        }

        composeRule.onNodeWithText("Sign In").performClick()
        composeRule.onNodeWithText("Please enter your email address.")
            .assertIsDisplayed()
    }

    @Test
    fun uc03_subjectCreation_requiresSubjectName() {
        composeRule.setContent {
            StudyMateTheme { CreateSubjectScreen() }
        }

        composeRule.onNodeWithText("Create subject +").performClick()
        composeRule.onNodeWithText("Please enter a subject name.")
            .assertIsDisplayed()
    }

    @Test
    fun uc04_subjectTaskCreation_submitsToCallback() {
        var submitted = false
        composeRule.setContent {
            StudyMateTheme {
                CreateTaskSubjectScreen(onCreateTaskClick = { submitted = true })
            }
        }

        composeRule.onNodeWithText("Create task").performClick()
        composeRule.runOnIdle { assertTrue(submitted) }
    }

    @Test
    fun uc05_groupCreation_disablesSubmitUntilNameIsEntered() {
        composeRule.setContent {
            StudyMateTheme { CreateGroupScreen() }
        }

        composeRule.onNodeWithText("Create group").assertIsNotEnabled()
    }

    @Test
    fun uc06_groupTaskCreation_submitsToCallback() {
        var submitted = false
        composeRule.setContent {
            StudyMateTheme {
                CreateTaskScreen(onCreateTaskClick = { submitted = true })
            }
        }

        composeRule.onNodeWithText("Create task").performClick()
        composeRule.runOnIdle { assertTrue(submitted) }
    }
}
