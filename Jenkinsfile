// ============================================================
// AI星辰WMS 持续集成流水线
//
// 流程：拉取代码 → 后端编译打包 → 前端类型检查与构建 → 冒烟测试 → 归档产物
// 冒烟测试需要一个已导入 schema.sql + data.sql + upgrade_20261206*.sql 的 MySQL，
// 以及一个可用的大模型（对话与识图）；没有大模型时用 ollama 档并跳过依赖模型的用例。
//
// Jenkins 侧准备：
//   1. 全局工具：JDK 17（别名 jdk17）、Maven 3.9+（别名 maven3）、NodeJS 22（别名 node22）
//   2. 凭据：wms-open-api-key（Secret text，开放接口密钥）、deepseek-api-key（大模型 Key，可选）
//   2. Jenkins 所在机器需有 JDK 17、Maven 3.9+、Node 22、Python 3，以及可访问的 MySQL（smart_wms 库已完成全部升级）
// ============================================================
pipeline {
    agent any

    options {
        timeout(time: 30, unit: 'MINUTES')
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        MAVEN_OPTS = '-Dmaven.repo.local=.m2 -Duser.timezone=Asia/Shanghai'
        DB_HOST = '127.0.0.1'
        DB_PORT = '3306'
        WMS_OPEN_API_KEY = credentials('wms-open-api-key')
        DEEPSEEK_API_KEY = credentials('deepseek-api-key')
    }

    stages {
        stage('拉取依赖') {
            steps {
                dir('smart-wms-frontend') {
                    sh 'corepack enable && pnpm install --frozen-lockfile'
                }
            }
        }

        stage('后端打包') {
            steps {
                withMaven(jdk: 'jdk17', maven: 'maven3', mavenOpts: '-Duser.timezone=Asia/Shanghai') {
                    dir('smart-wms-backend') {
                        sh 'mvn -B clean package -DskipTests'
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'smart-wms-backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('前端构建') {
            steps {
                withEnv(["PATH+NODE=${tool 'node22'}/bin"]) {
                    dir('smart-wms-frontend') {
                        sh 'pnpm exec vue-tsc --noEmit'
                        sh 'pnpm build'
                    }
                }
            }
        }

        stage('冒烟测试') {
            environment {
                BASE_URL = 'http://127.0.0.1:18080/api'
            }
            steps {
                // 在本机临时拉起后端（ollama 档：没有大模型 Key 也能启动），测试结束后关闭
                sh '''
                    cd smart-wms-backend
                    nohup java -jar target/smart-wms.jar --server.port=18080 --spring.profiles.active=ollama > ../wms-ci.log 2>&1 &
                    echo $! > ../wms-ci.pid
                '''
                script {
                    try {
                        timeout(time: 3, unit: 'MINUTES') {
                            // 未登录请求返回 HTTP 200 + 业务码 401，响应里出现 code 字段即说明服务已就绪
                            waitUntil {
                                sh(returnStatus: true, script: 'curl -s -m 2 http://127.0.0.1:18080/api/auth/info | grep -q code') == 0
                            }
                        }
                        // 冒烟脚本通过环境变量取地址：BASE_URL；P2-P5 脚本还需要 WMS_OPEN_API_KEY（已由 credentials 注入）。
                        // 未设置 WMS_OMS_CALLBACK_FILE 时，物流回调用例不比对回调文件。
                        sh '''
                            cd smart-wms-backend
                            python3 scripts/smoke_test.py
                            python3 scripts/smoke_test_p2p5.py
                        '''
                    } finally {
                        sh 'kill -9 $(cat wms-ci.pid) 2>/dev/null || true'
                    }
                }
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'smart-wms-backend/target/smart-wms.jar, smart-wms-frontend/dist/**', fingerprint: true
        }
        always {
            archiveArtifacts artifacts: 'wms-ci.log', allowEmptyArchive: true
        }
    }
}
