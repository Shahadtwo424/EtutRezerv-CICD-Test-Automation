pipeline {
    agent any

    triggers {
        pollSCM('* * * * *')
    }

    stages {
        stage('1. Code Commit & Checkout') {
            steps {
                echo 'GitHub deposundan en guncel kod cekiliyor...'
                checkout scm
            }
        }

        stage('2. Unit Test') {
            steps {
                echo 'Unit Testleri (12 Test) calistiriliyor...'
                bat 'mvnw.cmd test -Dtest=RezervasyonUnitTest'
            }
        }

        stage('3. Integration Test') {
            steps {
                echo 'Integration Testleri (6 Test) calistiriliyor...'
                bat 'mvnw.cmd test -Dtest=RezervasyonIntegrationTest'
            }
        }

        stage('4. E2E Test (Selenium)') {
            steps {
                echo 'Selenium WebDriver E2E Arayuz Testleri (4 Test) calistiriliyor...'
                bat 'mvnw.cmd test -Dtest=RezervasyonE2ETest'
            }
        }

        stage('5. AI Agent Test & Quality Gate') {
            environment {
                GEMINI_API_KEY = credentials('GEMINI_API_KEY')
            }
            steps {
                echo 'JaCoCo kod kapsama raporu uretiliyor...'
                bat 'mvnw.cmd test jacoco:report'
                echo 'Gercek AI Agent (Gemini LLM) test sonuclarini ve JaCoCo verilerini analiz ediyor...'
                bat 'python ai_agent.py'
                archiveArtifacts artifacts: 'ai-agent-report.md, target/site/jacoco/**', fingerprint: true
            }
        }

        stage('6. Deploy') {
            steps {
                echo 'Uretim paketi (Spring Boot JAR) olusturuluyor ve Deploy ediliyor...'
                bat 'mvnw.cmd package -DskipTests'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
                echo 'DEPLOY BASARILI! Uygulama yayina hazir.'
            }
        }
    }

    post {
        always {
            junit 'target/surefire-reports/*.xml'
        }
        failure {
            echo '[AI AGENT SELF-HEALING]: Hata tespit edildi ve Deploy durduruldu!'
        }
        success {
            echo '[PIPELINE TAMAMLANDI]: Tum testler, JaCoCo, AI Agent analizi ve Deploy basariyla tamamlandi!'
        }
    }
}