pipeline {
    agent any

    tools {
        maven 'Maven'
    }

    options {
        skipDefaultCheckout()
    }

    environment {
        JAVA_HOME = 'C:/Program Files/Java/jdk-27'

        PATH = "${JAVA_HOME}/bin;C:/Users/nadri/AppData/Local/Programs/DockerDesktop/resources/bin;${env.PATH}"

        DOCKER_EXE = 'C:/Users/nadri/AppData/Local/Programs/DockerDesktop/resources/bin/docker.exe'

        SONARQUBE_SERVER = 'SonarQubeServer'
        DOCKERHUB_CREDENTIALS_ID = 'naddri'
        DOCKERHUB_REPO = 'naddri/otp2'
        DOCKER_IMAGE_TAG = 'latest'
    }

    stages {

        stage('Checkout') {
            steps {
                git branch: 'master',
                    url: 'https://github.com/naddri/OhjelmistoTuotantoProjekti1'
            }
        }

        stage('Build and Test') {
            steps {
                dir('app') {
                    bat 'java -version'
                    bat 'mvn -version'
                    bat 'mvn clean verify'
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                dir('app') {
                    withCredentials([string(
                        credentialsId: 'SONAR_TOKEN',
                        variable: 'SONAR_TOKEN'
                    )]) {
                        withSonarQubeEnv('SonarQubeServer') {
                            bat '''
                                @echo off
                                mvn org.sonarsource.scanner.maven:sonar-maven-plugin:sonar ^
                                -Dsonar.projectKey=Studycard ^
                                -Dsonar.projectName=Studycard ^
                                -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml ^
                                -Dsonar.token=%SONAR_TOKEN%
                            '''
                        }
                    }
                }
            }
        }

        stage('Check Dockerfile') {
            steps {
                dir('app') {
                    bat 'dir'
                    bat 'if not exist ..\\docker\\Dockerfile exit /b 1'
                    bat 'if not exist target/flashcard-app-1.0-SNAPSHOT.jar exit /b 1'
                }
            }
        }

        stage('Build Docker Image') {
            steps {
                dir('app') {
                    bat '''
                        @echo off

                        if not exist "%DOCKER_EXE%" (
                            echo Docker.exe not found
                            exit /b 1
                        )

                        "%DOCKER_EXE%" --version
                        if errorlevel 1 exit /b 1

                        "%DOCKER_EXE%" info
                        if errorlevel 1 exit /b 1

                        "%DOCKER_EXE%" build -f ..\\docker\\Dockerfile -t "%DOCKERHUB_REPO%:%DOCKER_IMAGE_TAG%" .
                        if errorlevel 1 exit /b 1
                    '''
                }
            }
        }

        stage('Push Docker Image to Docker Hub') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'naddri',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_TOKEN'
                )]) {
                    bat '''
                        @echo off

                        echo %DOCKER_TOKEN%| "%DOCKER_EXE%" login -u "%DOCKER_USER%" --password-stdin
                        if errorlevel 1 exit /b 1

                        "%DOCKER_EXE%" push "%DOCKERHUB_REPO%:%DOCKER_IMAGE_TAG%"
                        if errorlevel 1 exit /b 1
                    '''
                }
            }
        }
    }

    post {
        always {
            junit testResults: 'app/target/surefire-reports/*.xml',
                  allowEmptyResults: true

            archiveArtifacts artifacts: 'app/target/site/jacoco/**/*',
                             allowEmptyArchive: true

            bat '''
                @echo off
                if exist "%DOCKER_EXE%" "%DOCKER_EXE%" logout
                exit /b 0
            '''
        }

        success {
            echo 'Studycard pipeline completed successfully!'
        }

        failure {
            echo 'Studycard pipeline failed. Check console output.'
        }
    }
}
