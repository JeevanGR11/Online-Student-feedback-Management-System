pipeline {
    agent any

    // Configure these exact tool names under Manage Jenkins -> Tools
    // (or remove the tools block if Java 17 and Maven are already on the agent PATH)
    tools {
        jdk 'JDK-17'
        maven 'Maven-3.9'
    }

    environment {
        APP_NAME = 'student-feedback-system'
        BACKEND_DIR = 'StudentFeedbackSystem/backend'
        SPRING_PROFILES_ACTIVE = 'test'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Environment Check') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'java -version'
                        sh 'mvn -version'
                    } else {
                        bat 'java -version'
                        bat 'mvn -version'
                    }
                }
            }
        }

        stage('Build') {
            steps {
                dir("${BACKEND_DIR}") {
                    script {
                        if (isUnix()) {
                            sh 'mvn -B clean test-compile'
                        } else {
                            bat 'mvn -B clean test-compile'
                        }
                    }
                }
            }
        }

        stage('Test') {
            steps {
                dir("${BACKEND_DIR}") {
                    script {
                        if (isUnix()) {
                            sh 'mvn -B test'
                        } else {
                            bat 'mvn -B test'
                        }
                    }
                }
            }
            post {
                always {
                    junit testResults: 'StudentFeedbackSystem/backend/target/surefire-reports/*.xml', allowEmptyResults: false
                }
            }
        }

        stage('Package') {
            steps {
                dir("${BACKEND_DIR}") {
                    script {
                        if (isUnix()) {
                            sh 'mvn -B package -DskipTests'
                        } else {
                            bat 'mvn -B package -DskipTests'
                        }
                    }
                }
            }
        }

        stage('Archive') {
            steps {
                archiveArtifacts artifacts: 'StudentFeedbackSystem/backend/target/*.jar', fingerprint: true, allowEmptyArchive: false
            }
        }

        stage('Report') {
            steps {
                echo "===================================================="
                echo "Application      : ${env.APP_NAME}"
                echo "Build Number     : #${env.BUILD_NUMBER}"
                echo "Git Branch       : ${env.GIT_BRANCH ?: 'main'}"
                echo "Test Reports     : StudentFeedbackSystem/backend/target/surefire-reports/*.xml"
                echo "Archived Artifact: StudentFeedbackSystem/backend/target/student-feedback-system-1.0.0.jar"
                echo "===================================================="
            }
        }
    }

    post {
        success {
            echo "Pipeline SUCCESS for ${env.APP_NAME} build #${env.BUILD_NUMBER}."
        }
        failure {
            echo "Pipeline FAILURE for ${env.APP_NAME} build #${env.BUILD_NUMBER}. Check JUnit reports and console logs."
        }
    }
}
