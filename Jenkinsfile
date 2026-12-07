pipeline {
    agent any
    tools { jdk 'jdk21'; maven 'maven3'; nodejs 'node24' }
    environment { OPENAI_API_KEY = credentials('openai-api-key') }
    stages {
        stage('Checkout')       { steps { checkout scm } }
        stage('Build & Test')   {
            steps { sh 'mvn -B clean verify' }
            post  { always { junit '**/target/surefire-reports/*.xml' } }
        }
        stage('Frontend')       { steps { dir('frontend') { sh 'npm ci && npx ng build --configuration production' } } }
        stage('Docker images')  { steps { sh 'docker compose build' } }
        stage('Deploy')         { when { branch 'main' } steps { sh 'docker compose up -d --wait' } }
    }
    post { success { archiveArtifacts artifacts: '*/target/*.jar', fingerprint: true } }
}
