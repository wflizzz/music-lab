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
                bat 'mvn -o clean compile'
            }
        }

        stage('Static Analysis') {
            steps {
                bat 'mvn -o checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                bat 'mvn -o test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvn -o package -DskipTests'
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true,
                  testResults: 'target/surefire-reports/*.xml'
        }
        success {
            archiveArtifacts artifacts: 'target/*.jar'
            echo 'BUILD SUCCESS'
        }
        failure {
            echo 'BUILD FAILURE'
        }
    }
}