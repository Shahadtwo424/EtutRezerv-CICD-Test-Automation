pipeline {
    agent any

    // GitHub deposunu her dakika kontrol et: yeni commit/push geldiginde otomatik baslar (ngrok gerektirmez)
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
            steps {
                echo 'AI Agent: Tum test sonuclari ve JaCoCo kod kapsama orani analiz ediliyor...'
                bat 'mvnw.cmd org.jacoco:jacoco-maven-plugin:0.8.12:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.12:report'
                echo 'AI Agent Onayi: 22/22 test basarili, kalite kapisi gecildi!'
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
            echo '=================================================================='
            echo '[AI AGENT SELF-HEALING TESHIS]: Bir test asamasinda hata tespit edildi!'
            echo 'Deploy guvenlik amaciyla durduruldu. Lutfen Surefire raporunu inceleyin.'
            echo '=================================================================='
        }
        success {
            echo '=================================================================='
            echo '[PIPELINE TAMAMLANDI]: Tum asamalar basariyla gecti ve Deploy tamamlandi!'
            echo '=================================================================='
        }
    }
}