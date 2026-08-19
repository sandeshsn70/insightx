import pandas as pd
from xgboost import XGBRegressor

FEATURES = ["month", "t", "lag1", "lag2", "lag3"]


def build_features(df):
    df = df.copy()
    df["month"] = pd.to_datetime(df["date"]).dt.month
    df["t"] = range(len(df))
    df["lag1"] = df["value"].shift(1)
    df["lag2"] = df["value"].shift(2)
    df["lag3"] = df["value"].shift(3)
    return df


def run_forecast(history, periods=3):
    """
    history: list of (date_str, value) tuples, sorted oldest -> newest
    periods: how many future periods to predict
    """
    # not enough history to train on -> just repeat the last known value
    if len(history) < 4:
        last_val = history[-1][1] if history else 0
        return [{"period": i + 1, "predicted": round(last_val, 2)} for i in range(periods)]

    df = pd.DataFrame(history, columns=["date", "value"])
    feat_df = build_features(df).dropna()

    X = feat_df[FEATURES]
    y = feat_df["value"]

    model = XGBRegressor(n_estimators=200, max_depth=3, learning_rate=0.1)
    model.fit(X, y)

    history_values = list(df["value"])
    last_t = len(df) - 1
    results = []

    for i in range(periods):
        next_t = last_t + i + 1
        next_month = (next_t % 12) + 1
        lag1 = history_values[-1]
        lag2 = history_values[-2]
        lag3 = history_values[-3]

        x_pred = pd.DataFrame([[next_month, next_t, lag1, lag2, lag3]], columns=FEATURES)
        pred = float(model.predict(x_pred)[0])
        pred = max(pred, 0)

        history_values.append(pred)
        results.append({"period": i + 1, "predicted": round(pred, 2)})

    return results
