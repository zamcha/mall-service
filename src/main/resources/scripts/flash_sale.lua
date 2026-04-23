-- KEYS[1]: Key chứa tồn kho (VD: flash_sale_stock:IPHONE15)
-- KEYS[2]: Key chứa danh sách user đã mua (VD: flash_sale_users:IPHONE15)
-- ARGV[1]: User ID đang mua
-- ARGV[2]: Số lượng mua (thường là 1)

local stockKey = KEYS[1]
local userHistoryKey = KEYS[2]
local userId = ARGV[1]
local quantity = tonumber(ARGV[2])

-- 1. Kiểm tra xem User đã mua chưa?
if redis.call('sismember', userHistoryKey, userId) == 1 then
    return -2 -- Mã lỗi: Đã mua rồi
end

-- 2. Kiểm tra tồn kho
local currentStock = tonumber(redis.call('get', stockKey) or "0")
if currentStock < quantity then
    return -1 -- Mã lỗi: Hết hàng
end

-- 3. Thực hiện Trừ kho và Lưu User
redis.call('decrby', stockKey, quantity)
redis.call('sadd', userHistoryKey, userId)

return 1 -- Thành công