const regs = {
    email: /^[\w-]+(\.[\w-]+)*@[\w-]+(\.[\w-]+)+$/,
    number:/^([0]|[1-9][0-9]*)$/,
    password:/^(?=.*\d)(?=.*[a-zA-Z])[\da-zA-Z~!@#$%^&*_]{8,}$/,
    shareCode: /^[A-Za-z0-9]+$/
}
/**
 * 验证规则函数
 * 
 * 该函数用于验证给定的值是否符合指定的正则表达式规则如果值为空，则视为验证通过
 * 
 * @param {Object} rule - 规则对象，包含正则表达式和错误消息属性
 * @param {string} value - 需要验证的值
 * @param {RegExp} reg - 正则表达式，用于测试value是否符合规则
 * @param {Function} callback - 回调函数，用于处理验证结果如果验证失败，应调用此函数并传入错误对象
 */
const verify = (rule,value,reg,callback) =>{
    // 检查value是否非空
    if(value){
        // 使用正则表达式测试value是否符合规则
        if(reg.test(value)){
            // 如果符合规则，调用回调函数不传入错误对象
            callback()
        }else{
            // 如果不符合规则，调用回调函数并传入包含错误消息的错误对象
            callback(new Error(rule.message))
        }
    }else{
        // 如果value为空，视为验证通过，调用回调函数不传入错误对象
        callback()
    }
}
export default {
    email: (rule,value,callback) => verify(rule,value,regs.email,callback),
    number: (rule,value,callback) => verify(rule,value,regs.number,callback),
    password: (rule,value,callback) => verify(rule,value,regs.password,callback),
    shareCode: (rule,value,callback) => verify(rule,value,regs.shareCode,callback)

}