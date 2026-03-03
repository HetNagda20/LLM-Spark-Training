# Distributed LLM Training — Spark + DeepLearning4J on AWS EMR

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

**Part 2 of 3** of the [Distributed LLM Inference Engine](https://github.com/HetNagda20/Distributed-LLM-Inference-Engine) project.

A distributed neural network training pipeline built with **Apache Spark** and **DeepLearning4J**, deployed on **AWS EMR**. Takes tokenized embeddings from Part 1 as input, generates sliding window datasets, trains a multi-layer neural network using Parameter Averaging, and produces detailed training reports.

---

## Architecture

```
Token Embeddings (Parquet — output of Part 1)
        ↓
SlidingWindow.scala — Spark distributed windowing
        ↓
NeuralNetTrain.scala — SparkDl4jMultiLayer training
        ↓
ReportGenerator.scala — Loss, gradient stats, memory usage
        ↓
Serialized Model (.zip) + Training Report
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Scala 2.12 |
| Distributed Processing | Apache Spark 3.5 |
| Neural Network | DeepLearning4J (SparkDl4jMultiLayer) |
| Data Format | Parquet |
| Cloud | AWS EMR, AWS S3 |
| Build | sbt + sbt-assembly |
| Testing | ScalaTest |
| Logging | Logback (SLF4J) |

---

## Project Structure

```
├── src/main/scala/com/het/nagda/
│   ├── CombinedClass.scala         # Main entry point, orchestrates pipeline
│   ├── SlidingWindow.scala         # Spark sliding window dataset generation
│   ├── NeuralNetTrain.scala        # Distributed DL4J model training
│   ├── ReportGenerator.scala       # Training loss, gradient & memory reporting
│   └── Models.scala                # TokenData and WindowedData case classes
└── src/test/scala/
    └── CombinedTestSuite.scala
```

---

## Prerequisites

- Java 8+, sbt 1.6+, Hadoop 3.x, Spark 3.5.x installed locally
- Output Parquet files from [Part 1](https://github.com/HetNagda20/LLM-Tokenization-MapReduce)
- AWS CLI configured with EMR/S3 permissions

---

## Getting Started

```bash
git clone https://github.com/HetNagda20/LLM-Spark-Training.git
cd LLM-Spark-Training
sbt clean compile
```

**Run locally:**
```bash
sbt run
```

**Run with Spark:**
```bash
spark-submit --class com.het.nagda.CombinedClass \
  target/scala-2.12/assembly.jar \
  path/to/input path/to/output
```

**Build JAR for EMR:**
```bash
sbt clean compile assembly
```

---

## Configuration

Edit `src/main/resources/application.conf`:

```hocon
inputPathSlidingWindow = "path/to/embeddings"
outputPathSlidingWindow = "path/to/windows"
finalmodelPath = "path/to/model.zip"
windowSize = 4
batchSize = 32
learningRate = 0.001
seed = 42
```

---

## Sample Training Report

```
=== Training Report ===
Final Training Loss: 0.0
Layer 0: Learning Rate: 0.001
Layer 1: Learning Rate: 0.001
Heap Memory Used: 156 MB
Time taken for training: 4171 ms
```

---

## Running Tests

```bash
sbt test
```

6 ScalaTest cases covering config validation, SparkSession creation, model serialization/deserialization, and sliding window generation.

---

## Limitations

- Requires Spark and Hadoop running locally for local execution
- Output file renaming only works locally, not on S3
- EMR instance profile must have S3 read/write permissions in the correct region

---

## Related Repos

| Part | Description | Link |
|---|---|---|
| Part 1 | MapReduce Tokenization Pipeline | [LLM-Tokenization-MapReduce](https://github.com/HetNagda20/LLM-Tokenization-MapReduce) |
| Part 2 | Spark + DeepLearning4J Training (this repo) | You are here |
| Part 3 | Akka HTTP + AWS Lambda Inference Engine | [Distributed-LLM-Inference-Engine](https://github.com/HetNagda20/Distributed-LLM-Inference-Engine) |

---

## License

MIT License — Copyright (c) 2024 Het Rajesh Nagda
