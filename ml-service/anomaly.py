import numpy as np


def find_anomalies(history, z_threshold=2.0):
    """
    history: list of (date_str, value) tuples
    flags points that are more than z_threshold standard deviations from the mean
    """
    if len(history) < 4:
        return []

    values = np.array([v for _, v in history], dtype=float)
    mean = values.mean()
    std = values.std()

    if std == 0:
        return []

    anomalies = []
    for date, val in history:
        z = (val - mean) / std
        if abs(z) >= z_threshold:
            anomalies.append({
                "date": date,
                "value": val,
                "z_score": round(float(z), 2),
                "type": "spike" if z > 0 else "drop"
            })

    return anomalies
