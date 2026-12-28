pipeline {
    agent { label 'milkapp-windows' }
    tools { maven 'MilkApp-Maven' }
    options {
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
        timeout(time: 45, unit: 'MINUTES')
    }
    triggers { pollSCM('H/5 * * * *') }
    stages {
        stage('Checkout') {
            steps {
                deleteDir()
                script {
                    def revision = checkout scm
                    env.SOURCE_BRANCH = revision.GIT_BRANCH
                    env.SOURCE_SHA = revision.GIT_COMMIT
                }
            }
        }
        stage('Build and test') {
            steps {
                bat 'mvn --version'
                bat 'python --version'
                bat 'python -m unittest discover -s ci'
                bat 'mvn -B -ntp -Dmaven.test.failure.ignore=false -DfailIfNoTests=true clean verify'
            }
            post { always { junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml' } }
        }
        stage('Deploy Green') {
            when {
                expression {
                    env.SOURCE_BRANCH in ['origin/main', 'main'] && env.MILKAPP_DEPLOY == 'true'
                }
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'milkapp-deploy',
                    usernameVariable: 'AWS_ACCESS_KEY_ID', passwordVariable: 'AWS_SECRET_ACCESS_KEY')]) {
                    bat '@python ci/deploy.py'
                }
            }
        }
    }
}
