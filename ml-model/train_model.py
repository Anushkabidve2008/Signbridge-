
import pandas as pd
import joblib

from pathlib import Path
from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, classification_report

# ==================================
# 1. FILE PATHS
# ==================================

BASE_DIR = Path(__file__).resolve().parent
DATA_FILE = BASE_DIR / "processed" / "number_landmarks.csv"
MODEL_FILE = BASE_DIR / "processed" / "number_model.pkl"

# ==================================
# 2. LOAD DATASET
# ==================================

if not DATA_FILE.exists():
    raise FileNotFoundError(f"Dataset not found: {DATA_FILE}")

df = pd.read_csv(DATA_FILE)

print("Dataset loaded successfully!")
print("Total records:", len(df))

# ==================================
# 3. PREPARE FEATURES AND LABELS
# ==================================

feature_columns = [
    column for column in df.columns
    if column.startswith(("x", "y", "z"))
]

X = df[feature_columns].fillna(0)
y = df["label"].astype(str)

print("Number of features:", len(feature_columns))
print("Number of labels:", y.nunique())

# ==================================
# 4. CHECK DATA
# ==================================

class_counts = y.value_counts()

print("\nRecords per label:")
print(class_counts)

if class_counts.min() < 2:
    raise ValueError(
        "Every label needs at least 2 records for training."
    )

# ==================================
# 5. SPLIT DATA
# ==================================

X_train, X_test, y_train, y_test = train_test_split(
    X,
    y,
    test_size=0.25,
    random_state=42,
    stratify=y
)

# ==================================
# 6. TRAIN MODEL
# ==================================

model = RandomForestClassifier(
    n_estimators=200,
    random_state=42
)
print("\nTraining model...")

model.fit(X_train, y_train)

# ==================================
# 7. EVALUATE MODEL
# ==================================

predictions = model.predict(X_test)

accuracy = accuracy_score(y_test, predictions)

print("\nModel training completed!")
print("Test accuracy:", round(accuracy * 100, 2), "%")

print("\nClassification Report:")
print(
    classification_report(
        y_test,
        predictions,
        zero_division=0
    )
)

# ==================================
# 8. SAVE MODEL
# ==================================

joblib.dump(
    {
        "model": model,
        "features": feature_columns
    },
    MODEL_FILE
)

print("\nModel saved successfully!")
print("Location:", MODEL_FILE)
