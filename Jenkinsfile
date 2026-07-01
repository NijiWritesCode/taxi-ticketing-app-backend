pipeline {
  agent none

  environment {
    APP_NAME    = "busgo-backend"
    REGISTRY    = "registry.busgo.ng"
    IMAGE       = "${REGISTRY}/${APP_NAME}"
    SONAR       = credentials('sonar-token')
    REGCREDS    = credentials('docker-registry-creds')
    DEPLOY_KEY  = credentials('deploy-ssh-key')
  }

  options {
    buildDiscarder(logRotator(numToKeepStr: '10'))
    timeout(time: 60, unit: 'MINUTES')
    disableConcurrentBuilds(abortPrevious: true)
    timestamps()
  }

  stages {

    stage('Checkout') {
      agent { label 'build' }
      steps {
        checkout scm
        script { env.GIT_COMMIT_SHORT = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim() }
      }
    }

    stage('Compile') {
      agent { docker { image 'eclipse-temurin:17-jdk-alpine' } }
      steps { sh './mvnw compile -q --no-transfer-progress' }
    }

    stage('Unit Tests') {
      agent { docker { image 'eclipse-temurin:17-jdk-alpine' } }
      steps { sh './mvnw test --no-transfer-progress' }
      post {
        always {
          junit '**/target/surefire-reports/*.xml'
          jacoco execPattern: '**/jacoco.exec',
                 minimumInstructionCoverage: '70',
                 minimumBranchCoverage: '60'
        }
      }
    }

    stage('Integration Tests') {
      agent { label 'docker-enabled' }
      steps { sh './mvnw verify -Pintegration --no-transfer-progress' }
      post { always { junit '**/target/failsafe-reports/*.xml' } }
    }

    stage('SonarQube Analysis') {
      agent { docker { image 'eclipse-temurin:17-jdk-alpine' } }
      steps {
        sh """
          ./mvnw sonar:sonar \
            -Dsonar.host.url=https://sonar.busgo.ng \
            -Dsonar.login=${SONAR} \
            -Dsonar.projectKey=${APP_NAME} \
            -q --no-transfer-progress
        """
      }
    }

    stage('OWASP Dependency Check') {
      agent { docker { image 'eclipse-temurin:17-jdk-alpine' } }
      steps {
        sh './mvnw org.owasp:dependency-check-maven:check --no-transfer-progress'
      }
      post {
        always { dependencyCheckPublisher pattern: '**/dependency-check-report.xml' }
      }
    }

    stage('Docker Build') {
      agent { label 'docker-enabled' }
      steps {
        sh """
          docker build \
            --build-arg BUILD_DATE=\$(date -u +"%Y-%m-%dT%H:%M:%SZ") \
            --build-arg GIT_COMMIT=${GIT_COMMIT_SHORT} \
            --build-arg VERSION=${BUILD_NUMBER} \
            -t ${IMAGE}:${BUILD_NUMBER} \
            -t ${IMAGE}:latest \
            .
        """
      }
    }

    stage('Trivy Security Scan') {
      agent { label 'docker-enabled' }
      steps {
        sh """
          trivy image \
            --severity HIGH,CRITICAL \
            --exit-code 1 \
            ${IMAGE}:${BUILD_NUMBER}
        """
      }
    }

    stage('Push Image') {
      agent { label 'docker-enabled' }
      steps {
        sh """
          echo ${REGCREDS_PSW} | docker login ${REGISTRY} -u ${REGCREDS_USR} --password-stdin
          docker push ${IMAGE}:${BUILD_NUMBER}
          docker push ${IMAGE}:latest
        """
      }
    }

    stage('Deploy Staging') {
      agent { label 'deploy' }
      steps {
        sh """
          IMAGE_TAG=${BUILD_NUMBER} \
          docker stack deploy \
            --compose-file docker-compose.staging.yml \
            --with-registry-auth \
            busgo-staging
        """
        sleep(time: 20, unit: 'SECONDS')
      }
    }

    stage('Smoke Tests (Staging)') {
      agent { docker { image 'eclipse-temurin:17-jdk-alpine' } }
      environment { STAGING_URL = "https://staging-api.busgo.ng" }
      steps {
        sh """
          ./mvnw test -Psmoke \
            -Dbase.url=${STAGING_URL} \
            --no-transfer-progress
        """
      }
    }

    stage('Promote to Production') {
      when { branch 'main' }
      agent { label 'deploy' }
      input {
        message "Deploy build ${BUILD_NUMBER} (${GIT_COMMIT_SHORT}) to production?"
        ok      "Deploy to Production"
        parameters {
          booleanParam(name: 'CONFIRM', defaultValue: false,
                       description: 'Check to confirm production deployment')
        }
      }
      steps {
        script {
          if (!params.CONFIRM)
            error("Production deployment was not confirmed")
        }
        sh """
          IMAGE_TAG=${BUILD_NUMBER} \
          docker stack deploy \
            --compose-file docker-compose.prod.yml \
            --with-registry-auth \
            busgo-prod
        """
      }
    }
  }

  post {
    success {
      slackSend channel: '#deployments',
                color: 'good',
                message: "✅ ${APP_NAME} build #${BUILD_NUMBER} deployed to production"
    }
    failure {
      slackSend channel: '#alerts',
                color: 'danger',
                message: "❌ ${APP_NAME} build #${BUILD_NUMBER} FAILED. Check: ${BUILD_URL}"
      emailext subject: "FAILED: ${APP_NAME} build #${BUILD_NUMBER}",
               body: "Build failed. Console: ${BUILD_URL}console",
               to: 'backend-team@busgo.ng'
    }
  }
}
