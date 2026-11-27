import axios from "axios"
import { ElLoading } from "element-plus"
import router from "@/router"
import { checkSession, setAccess } from './session'
import Message from '../utils/Message'

function returnToLogin(state) {
    const current = router.currentRoute.value
    if (current.name === 'login') return
    setAccess(state)
    router.replace({ name: 'login', query: { next: current.fullPath } })
}

// 定义请求头类型
const contentTypeForm = 'application/x-www-form-urlencoded;charset=UTF-8'
const contentTypeJson = 'application/json'
const responseTypeJson = "json"

let loading = null

// 创建 axios 实例
const instance = axios.create({
    baseURL: '/api',
    timeout: 30 * 1000,
})

// 请求拦截器
instance.interceptors.request.use(
    (config) => {
        if (config.showLoading) {
            loading = ElLoading.service({
                lock: true,
                text: '加载中...',
                background: 'rgba(0,0,0,0.7)',
            })
        }
        return config
    },
    (error) => {
        if (loading && error.config?.showLoading) {
            loading.close()
        }
        Message.error("请求发送失败")
        return Promise.reject({ showError: false, msg: "请求发送失败" })
    }
)

// 响应拦截器
instance.interceptors.response.use(
    async (response) => {
        const { showLoading, errorCallback, showError = true, responseType } = response.config
        if (showLoading && loading) {
            loading.close()
        }

        const responseData = response.data
        const binary = responseType === "arraybuffer" || responseType === "blob"
        // 文件流被拒绝时，服务端会返回 JSON。用会话查询区分权限变化和普通资源错误。
        if (response.config.url?.startsWith('/admin/') &&
            (responseData.code === 404 || (binary && response.headers['content-type']?.includes('application/json')))) {
            const state = await checkSession()
            if (state !== 'admin') {
                returnToLogin(state)
                return Promise.reject({ showError: false })
            }
        }
        if (binary) {
            return responseData
        }

        if (responseData.code === 200) {
            return responseData
        } else if (responseData.code === 901) {
            returnToLogin('login')
            return Promise.reject({ showError: false, msg: "登录超时" })
        } else {
            if (errorCallback) {
                errorCallback(responseData.info)
            }
            return Promise.reject({ showError: showError, msg: responseData.info })
        }
    },
    (error) => {
        if (error.config?.showLoading && loading) {
            loading.close()
        }
        
        let errorMsg = '网络异常'
        if (error.code === 'ECONNABORTED') {
            errorMsg = '请求超时，请稍后重试'
        } else if (error.response) {
            switch (error.response.status) {
                case 401:
                    errorMsg = '未授权，请重新登录'
                    returnToLogin('login')
                    break
                case 403:
                    returnToLogin('denied')
                    errorMsg = '拒绝访问'
                    break
                case 404:
                    errorMsg = '请求地址不存在'
                    break
                case 500:
                    errorMsg = '服务器错误'
                    break
                default:
                    errorMsg = `连接错误 ${error.response.status}`
            }
        }
        
        return Promise.reject({ showError: true, msg: errorMsg })
    }
)

const createFormData = (params) => {
    const formData = new FormData()
    if (params) {
        for (let key in params) {
            if (Object.hasOwn(params, key) && params[key] != null && params[key] !== "") {
                formData.append(key, params[key])
            }
        }
    }
    return formData
}

const request = async (config) => {
    const { url, params, dataType, showLoading = true, responseType = responseTypeJson } = config
    let contentType = contentTypeForm
    let formData = createFormData(params)

    if (dataType === "json") {
        contentType = contentTypeJson
    }

    const headers = {
        'Content-Type': contentType,
        'X-Requested-With': 'XMLHttpRequest',
    }

    try {
        const response = await instance.post(url, formData, {
            onUploadProgress: (event) => {
                if (config.uploadProgressCallback) {
                    config.uploadProgressCallback(event)
                }
            },
            responseType: responseType,
            headers: headers,
            showLoading: showLoading,
            errorCallback: config.errorCallback,
            showError: config.showError,
        })
        return response
    } catch (error) {
        if (error.showError) {
            Message.error(error.msg)
        }
        return null
    }
}

export default request
