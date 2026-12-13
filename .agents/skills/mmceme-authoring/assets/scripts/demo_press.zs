import mods.mmceguiext.MMCEGEEvents;
import mods.mmceguiext.ControllerButtonClickEvent;
import mods.modularmachinery.MMEvents;
import mods.modularmachinery.ControllerGUIRenderEvent;

val machineId = "demo_press";

MMCEGEEvents.onControllerButtonClick(machineId, function(event as ControllerButtonClickEvent) {
    if (event.buttonId == "demo_count") {
        event.addCustomFloat("demo_clicks", 1.0 as float);
    }
});

MMEvents.onControllerGUIRender(machineId, function(event as ControllerGUIRenderEvent) {
    val data = event.controller.customData.asMap();
    val clicks = isNull(data["demo_clicks"]) ? 0 : data["demo_clicks"].asInt();
    val level = isNull(data["demo_level"]) ? 0 : data["demo_level"].asInt();
    var lines as string[] = [
        "点击次数 " + clicks,
        "设定值 " + level
    ];
    event.extraInfo = lines;
});
