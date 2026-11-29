"""Validate minimal device status before storing an authenticated report."""

NETWORKS={"wifi","cellular","ethernet","other","none"}

def validate_device_status(value):
    if not isinstance(value,dict) or set(value)-{"battery_percent","charging","network","network_validated"}:
        raise ValueError("Invalid device status")
    out={}
    if "battery_percent" in value:
        percent=value["battery_percent"]
        if type(percent) is not int or not 0<=percent<=100:raise ValueError("Invalid battery percentage")
        out["battery_percent"]=percent
    for key in ("charging","network_validated"):
        if key in value:
            if type(value[key]) is not bool:raise ValueError("Invalid status flag")
            out[key]=value[key]
    if "network" in value:
        if not isinstance(value["network"],str) or value["network"] not in NETWORKS:raise ValueError("Invalid network type")
        out["network"]=value["network"]
    if out.get("network")=="none" and out.get("network_validated") is True:raise ValueError("Inconsistent network status")
    return out
