-- Written with the names from lua-api
local ticks = 0
local waited = false
wait(0.5, function() waited = true end)
Event.registerEvent("onTick", function() ticks = ticks + 1 end)
Event.registerEvent("onStock", function(stock)
    if waited and ticks > 5 then
        stock.IR.setThrottle(0.25)
        Augment.setRedstone(7)
    end
end)
