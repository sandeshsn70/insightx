def find_root_cause(current: dict, previous: dict, top_n: int = 5):
    """
    current / previous: {"Product A": 12000, "Product B": 8000, ...}
    returns the dimensions (products/regions) that changed the most, biggest movers first
    """
    keys = set(current.keys()) | set(previous.keys())
    drivers = []

    for k in keys:
        cur = current.get(k, 0)
        prev = previous.get(k, 0)
        delta = cur - prev
        delta_pct = (delta / prev * 100) if prev else 0

        drivers.append({
            "dimension": k,
            "current": round(cur, 2),
            "previous": round(prev, 2),
            "delta": round(delta, 2),
            "delta_percent": round(delta_pct, 2)
        })

    drivers.sort(key=lambda d: abs(d["delta"]), reverse=True)
    return drivers[:top_n]
