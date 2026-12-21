
import tensorflow as tf
from pathlib import Path

# Project and dataset paths
BASE_DIR = Path(__file__).resolve().parent
DATASET_DIR = BASE_DIR / "assets" / "alphabets"

IMG_SIZE = (128, 128)
BATCH_SIZE = 32
EPOCHS = 20
SEED = 42

print("TensorFlow:", tf.__version__)
print("Dataset:", DATASET_DIR)

if not DATASET_DIR.exists():
    raise FileNotFoundError("Alphabet dataset folder not found!")

# Load alphabet images
train_data = tf.keras.utils.image_dataset_from_directory(
    DATASET_DIR,
    validation_split=0.2,
    subset="training",
    seed=SEED,
    image_size=IMG_SIZE,
    batch_size=BATCH_SIZE,
    label_mode="int"
)

val_data = tf.keras.utils.image_dataset_from_directory(
    DATASET_DIR,
    validation_split=0.2,
    subset="validation",
    seed=SEED,
    image_size=IMG_SIZE,
    batch_size=BATCH_SIZE,
    label_mode="int"
)

class_names = train_data.class_names
num_classes = len(class_names)

print("Alphabet classes:", class_names)
print("Total classes:", num_classes)

if num_classes != 26:
    raise ValueError("Expected 26 alphabet folders!")

# Improve data loading
AUTOTUNE = tf.data.AUTOTUNE
train_data = train_data.cache().shuffle(500).prefetch(AUTOTUNE)
val_data = val_data.cache().prefetch(AUTOTUNE)

# Data augmentation
augmentation = tf.keras.Sequential([
    tf.keras.layers.RandomRotation(0.05),
    tf.keras.layers.RandomZoom(0.1),
    tf.keras.layers.RandomTranslation(0.05, 0.05)
])

# CNN model
model = tf.keras.Sequential([
    tf.keras.layers.Input(shape=(128, 128, 3)),
    augmentation,
    tf.keras.layers.Rescaling(1.0 / 255),

    tf.keras.layers.Conv2D(32, 3, activation="relu"),
    tf.keras.layers.MaxPooling2D(),

    tf.keras.layers.Conv2D(64, 3, activation="relu"),
    tf.keras.layers.MaxPooling2D(),

    tf.keras.layers.Conv2D(128, 3, activation="relu"),
    tf.keras.layers.MaxPooling2D(),

    tf.keras.layers.Flatten(),
    tf.keras.layers.Dense(128, activation="relu"),
    tf.keras.layers.Dropout(0.4),
    tf.keras.layers.Dense(num_classes, activation="softmax")
])

model.compile(
    optimizer="adam",
    loss="sparse_categorical_crossentropy",
    metrics=["accuracy"]
)

model.summary()

# Stop automatically if validation stops improving
callbacks = [
    tf.keras.callbacks.EarlyStopping(
        monitor="val_loss",
        patience=4,
        restore_best_weights=True
    ),
    tf.keras.callbacks.ReduceLROnPlateau(
        monitor="val_loss",
        patience=2
    )
]

# Train model
history = model.fit(
    train_data,
    validation_data=val_data,
    epochs=EPOCHS,
    callbacks=callbacks
)

# Save trained model
model.save(BASE_DIR / "alphabet_model.keras")

# Save alphabet labels
(BASE_DIR / "alphabet_labels.txt").write_text(
    "\n".join(class_names),
    encoding="utf-8"
)

# Convert to TensorFlow Lite
converter = tf.lite.TFLiteConverter.from_keras_model(model)
tflite_model = converter.convert()

(BASE_DIR / "alphabet_model.tflite").write_bytes(tflite_model)

print("\nTRAINING COMPLETED!")
print("Model saved: alphabet_model.keras")
print("TFLite saved: alphabet_model.tflite")
print("Labels saved: alphabet_labels.txt")
