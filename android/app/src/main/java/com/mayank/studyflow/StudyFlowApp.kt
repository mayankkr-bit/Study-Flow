package com.mayank.studyflow

import android.app.Application
import com.mayank.studyflow.analytics.StudyFlowAnalytics
import com.mayank.studyflow.data.StudyFlowRepository

class StudyFlowApp : Application() {
    lateinit var repository: StudyFlowRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = StudyFlowRepository(this)
        StudyFlowAnalytics.init(this)
    }
}
