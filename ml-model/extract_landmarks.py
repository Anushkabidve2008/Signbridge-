
import cv2
import mediapipe as mp
import pandas as pd
from pathlib import Path

# =====================================
# 1. PROJECT PATHS
# =====================================

PROJECT_DIR = Path(__file__).resolve().parent.parent
DATASET_DIR = PROJECT_DIR / "dataset"
MODEL_PATH = Path(__file__).resolve().parent / "hand_landmarker.task"
OUTPUT_DIR = Path(__file__).resolve().parent / "processed"

OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

# =====================================
# 2. CHECK FILES
# =====================================

if not MODEL_PATH.exists():
    raise FileNotFoundError(
        f"Hand model not found: {MODEL_PATH}"
    )

if not DATASET_DIR.exists():
    raise FileNotFoundError(
        f"Dataset folder not found: {DATASET_DIR}"
    )

video_files = sorted([
    file for file in DATASET_DIR.glob("*.mp4")
    if file.name != "Numbers_(0-1_Crore).mp4"
])

if not video_files:
    raise FileNotFoundError("No MP4 videos found!")

print("Videos found:", len(video_files))

# =====================================
# 3. MEDIAPIPE HAND LANDMARKER
# =====================================

BaseOptions = mp.tasks.BaseOptions
HandLandmarker = mp.tasks.vision.HandLandmarker
HandLandmarkerOptions = mp.tasks.vision.HandLandmarkerOptions
VisionRunningMode = mp.tasks.vision.RunningMode

options = HandLandmarkerOptions(
    base_options=BaseOptions(
        model_asset_path=str(MODEL_PATH)
    ),
    running_mode=VisionRunningMode.VIDEO,
    num_hands=2
)

# =====================================
# 4. EXTRACT HAND LANDMARKS
# =====================================

rows = []
global_timestamp_ms = 0

with HandLandmarker.create_from_options(options) as landmarker:

    for video_path in video_files:

        label = video_path.stem.split("_")[0]

        print("\nProcessing:", video_path.name)

        cap = cv2.VideoCapture(str(video_path))

        if not cap.isOpened():
            print("Cannot open:", video_path.name)
            continue

        fps = cap.get(cv2.CAP_PROP_FPS)

        if fps <= 0:
            fps = 30

        frame_number = 0
        detected_frames = 0

        while True:

            success, frame = cap.read()

            if not success:
                break

            frame_number += 1

            rgb_frame = cv2.cvtColor(
                frame,
                cv2.COLOR_BGR2RGB
            )

            mp_image = mp.Image(
                image_format=mp.ImageFormat.SRGB,
                data=rgb_frame
            )

            # Keep timestamps increasing across videos
            global_timestamp_ms += max(
                1, int(1000 / fps)
            )

            timestamp_ms = global_timestamp_ms

            result = landmarker.detect_for_video(
                mp_image,
                timestamp_ms
            )

            if result.hand_landmarks:

                for hand_index, hand in enumerate(
                    result.hand_landmarks
                ):

                    record = {
                        "label": label,
                        "video": video_path.name,
                        "frame": frame_number,
                        "hand": hand_index
                    }

                    # Save 21 hand landmarks
                    for i, landmark in enumerate(hand):

                        record[f"x{i}"] = landmark.x
                        record[f"y{i}"] = landmark.y
                        record[f"z{i}"] = landmark.z

                    rows.append(record)
                    detected_frames += 1

        cap.release()

        print(
            "Frames with detected hands:",
            detected_frames
        )

# =====================================
# 5. SAVE CSV FILE
# =====================================

if rows:

    df = pd.DataFrame(rows)

    output_file = OUTPUT_DIR / "number_landmarks.csv"

    df.to_csv(output_file, index=False)

    print("\n================================")
    print("LANDMARK EXTRACTION COMPLETED!")
    print("================================")

    print("Output file:", output_file)
    print("Total hand records:", len(df))
    print("Total number labels:", df["label"].nunique())

    print("\nRecords per number:")
    print(df.groupby("label").size())

else:

    print("\nNo hand landmarks detected.")
    print("Please check your dataset videos.")
