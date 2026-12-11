pipeline {
    agent any
    environment {
    MAVEN_OPTS = '-Dmaven.repo.local=C:/ProgramData/Jenkins/maven-repository'
    }
    options {
        skipDefaultCheckout(true)
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Build') {
            steps {
                script {
                    if (isUnix()) { sh 'mvn clean compile' }
                    else { bat 'mvn clean compile' }
                }
            }
        }
        stage('Static Analysis') {
            steps {
                script {
                    if (isUnix()) { sh 'mvn checkstyle:check' }
                    else { bat 'mvn checkstyle:check' }
                }
            }
        }
        stage('Test') {
            steps {
                script {
                    if (isUnix()) { sh 'mvn test' }
                    else { bat 'mvn test' }
                }
            }
            post {
                always {
                    junit 'target/surefire-reports/TEST-*.xml'
                }
            }
        }
        stage('Package') {
            steps {
                script {
                    if (isUnix()) { sh 'mvn package -DskipTests' }
                    else { bat 'mvn package -DskipTests' }
                }
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }
    }
}
