pipeline {
    agent any

    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'], description: 'Application environment')
    }

    environment {
        MAVEN_OPTS = '-Dmaven.repo.local=C:/ProgramData/Jenkins/maven-repository'
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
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
                bat 'mvn -o package -DskipTests dependency:copy-dependencies -DincludeScope=runtime'
            }
        }

        stage('Configuration Check') {
            steps {
                script {
                    if (!(params.APP_ENV in ['dev', 'test'])) {
                        error('Unsupported application environment')
                    }
                    env.APP_ENV = params.APP_ENV
                    env.APP_CONFIG = "config/${params.APP_ENV}.properties"
                }
                bat '''
                    @echo off
                    java "-Dapp.expectedEnvironment=%APP_ENV%" "-Dapp.config=%APP_CONFIG%" -jar target/music-lab-1.0-SNAPSHOT.jar --check-config
                '''
            }
        }

        stage('Application Demo') {
            steps {
                withCredentials([string(credentialsId: 'music-admin-token', variable: 'MUSIC_ADMIN_TOKEN')]) {
                    bat '''
                        @echo off
                        java "-Dapp.expectedEnvironment=%APP_ENV%" "-Dapp.config=%APP_CONFIG%" -jar target/music-lab-1.0-SNAPSHOT.jar --demo-with-account
                    '''
                }
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true,
                  testResults: 'target/surefire-reports/*.xml'
        }
        success {
            archiveArtifacts artifacts: 'target/*.jar,target/dependency/*.jar'
            echo 'BUILD SUCCESS'
        }
        failure {
            echo 'BUILD FAILURE'
        }
    }
}
