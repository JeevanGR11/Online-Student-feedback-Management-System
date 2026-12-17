pipeline {
    agent any

    parameters {
        booleanParam(
            name: 'DEPLOY_TO_PROD',
            defaultValue: false,
            description: 'Explicitly authorize production deployment after manual confirmation'
        )
        choice(
            name: 'TARGET_ENV',
            choices: ['staging', 'production'],
            description: 'Target deployment environment'
        )
    }

    // Configure these exact tool names under Manage Jenkins -> Tools
    // (or remove the tools block if Java 17 and Maven are already on the agent PATH)
    tools {
        jdk 'JDK-17'
        maven 'Maven-3.9'
    }

    environment {
        APP_NAME = 'student-feedback-system'
        BACKEND_DIR = 'StudentFeedbackSystem/backend'
        FRONTEND_DIR = 'StudentFeedbackSystem/frontend'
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
                        sh 'docker --version'
                    } else {
                        bat 'java -version'
                        bat 'mvn -version'
                        bat 'docker --version'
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

        stage('Docker Image Build') {
            steps {
                script {
                    if (isUnix()) {
                        sh "docker build -t ${env.APP_NAME}-backend:${env.BUILD_NUMBER} -t ${env.APP_NAME}-backend:latest ${env.BACKEND_DIR}"
                        sh "docker build -t ${env.APP_NAME}-frontend:${env.BUILD_NUMBER} -t ${env.APP_NAME}-frontend:latest ${env.FRONTEND_DIR}"
                    } else {
                        bat "docker build -t ${env.APP_NAME}-backend:${env.BUILD_NUMBER} -t ${env.APP_NAME}-backend:latest ${env.BACKEND_DIR}"
                        bat "docker build -t ${env.APP_NAME}-frontend:${env.BUILD_NUMBER} -t ${env.APP_NAME}-frontend:latest ${env.FRONTEND_DIR}"
                    }
                }
            }
        }

        stage('Deployment Config Validation') {
            steps {
                withEnv([
                    'DB_USERNAME=ci_validation_user',
                    'DB_PASSWORD=ci_validation_placeholder',
                    'MYSQL_ROOT_PASSWORD=ci_validation_root_placeholder',
                    'JWT_SECRET=ci_validation_secret_placeholder_min_32_chars',
                    'CORS_ALLOWED_ORIGINS=https://example.edu'
                ]) {
                    script {
                        if (!fileExists('StudentFeedbackSystem/backend/src/main/resources/application-prod.properties')) {
                            error('Missing production backend profile application-prod.properties')
                        }
                        if (!fileExists('StudentFeedbackSystem/database/prod-setup.sql')) {
                            error('Missing production database setup script prod-setup.sql')
                        }
                        if (isUnix()) {
                            sh 'docker compose -f docker-compose.yml config -q'
                            sh 'docker compose -f docker-compose.prod.yml config -q'
                        } else {
                            bat 'docker compose -f docker-compose.yml config -q'
                            bat 'docker compose -f docker-compose.prod.yml config -q'
                        }
                    }
                }
            }
        }

        stage('Deploy') {
            when {
                allOf {
                    branch 'main'
                    expression { return params.DEPLOY_TO_PROD == true }
                }
            }
            steps {
                input message: "Confirm deployment of build #${env.BUILD_NUMBER} to ${params.TARGET_ENV}?", ok: 'Authorize Deploy'
                // Store Secret Text credential ID 'deploy-hook-url' under Manage Jenkins -> Credentials before enabling
                withCredentials([string(credentialsId: 'deploy-hook-url', variable: 'DEPLOY_HOOK_URL')]) {
                    script {
                        if (isUnix()) {
                            sh 'curl -fsS -X POST "$DEPLOY_HOOK_URL"'
                        } else {
                            bat 'curl -fsS -X POST "%DEPLOY_HOOK_URL%"'
                        }
                    }
                }
            }
        }

        stage('Report') {
            steps {
                echo "===================================================="
                echo "Application       : ${env.APP_NAME}"
                echo "Build Number      : #${env.BUILD_NUMBER}"
                echo "Git Branch        : ${env.GIT_BRANCH ?: 'main'}"
                echo "Target Environment: ${params.TARGET_ENV}"
                echo "Deploy Authorized : ${params.DEPLOY_TO_PROD}"
                echo "Test Reports      : StudentFeedbackSystem/backend/target/surefire-reports/*.xml"
                echo "Archived Artifact : StudentFeedbackSystem/backend/target/student-feedback-system-1.0.0.jar"
                echo "Docker Images     : ${env.APP_NAME}-backend:${env.BUILD_NUMBER}, ${env.APP_NAME}-frontend:${env.BUILD_NUMBER}"
                echo "Compose Validated : docker-compose.yml, docker-compose.prod.yml"
                echo "===================================================="
            }
        }
    }

    post {
        success {
            echo "Pipeline SUCCESS for ${env.APP_NAME} build #${env.BUILD_NUMBER}."
        }
        failure {
            echo "Pipeline FAILURE for ${env.APP_NAME} build #${env.BUILD_NUMBER}. Check JUnit reports, Docker build logs, and console output."
        }
    }
}
