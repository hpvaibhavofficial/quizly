"""
FastAPI Quiz Generation Service
Serves quiz questions for Quizly app (static quizzes and 1v1 multiplayer)
"""

import os
import traceback
from typing import Optional, List
from fastapi import FastAPI, Query, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, ConfigDict, Field
from dotenv import load_dotenv

# Load .env from Quiz_Python folder (same directory as main.py)
load_dotenv(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".env"))

from quiz_generator import generate_quiz, generate_quiz_from_text, QuizResponse as GeneratorResponse

app = FastAPI(
    title="Quizly Quiz Generator",
    description="AI-powered quiz generation (OpenAI ChatGPT via LangChain)",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


class Question(BaseModel):
    """Question model matching Spring Boot backend expectations"""
    model_config = ConfigDict(populate_by_name=True)

    question: str
    options: List[str]
    correctAnswer: int
    correctAnswers: Optional[List[int]] = None
    sourceLabel: Optional[str] = None
    sourceYear: Optional[int] = None


class QuizResponse(BaseModel):
    """Response model matching Spring Boot backend expectations"""
    category: str
    difficulty: str
    questions: List[Question]


class GenerateFromTextRequest(BaseModel):
    """Request body for generate-from-text (e.g. PDF content)"""
    text: str
    num_questions: int = 10
    difficulty: str = "medium"


class GenerateQuizBody(BaseModel):
    """POST body for /quiz/generate — avoids huge GET query strings (Railway/nginx limits)."""
    model_config = ConfigDict(populate_by_name=True)

    category: str = Field(default="General Knowledge")
    difficulty: str = Field(default="medium")
    country: Optional[str] = None
    limit: int = Field(default=10, ge=1, le=50)
    exam_mode: bool = Field(default=False, alias="examMode")
    negative_marking_requested: bool = Field(default=False, alias="negativeMarkingRequested")
    reasoning_only: bool = Field(default=False, alias="reasoningOnly")
    tone: str = Field(default="exam", description="exam | practice | fun")


SUPPORTED_TOPICS = {
    "General Knowledge": "general_knowledge",
    "Science": "science",
    "History": "history",
    "Geography": "geography",
    "Sports": "sports",
    "Entertainment": "entertainment",
    "Technology": "technology",
    "Mathematics": "mathematics",
    "Physics": "physics",
    "Chemistry": "chemistry",
    "Biology": "biology",
    "Computer_Science": "computer_science",
    "NEET_UG": "neet_ug",
    "JEE": "jee",
    "GATE": "gate",
    "UPSC": "upsc",
    "Literature": "literature",
    "Art": "art",
    "Music": "music",
    "Movies": "movies",
    "Current_Affairs": "current_affairs",
    "Reasoning_Logic": "reasoning_logic",
}


@app.get("/")
async def root():
    """Health check endpoint"""
    return {
        "status": "running",
        "service": "Quizly Quiz Generator",
        "version": "1.0.0"
    }


@app.get("/topics")
async def get_topics():
    """Get list of supported quiz topics"""
    return {
        "topics": list(SUPPORTED_TOPICS.keys()),
        "count": len(SUPPORTED_TOPICS)
    }


def _generate_quiz_sync(
    category: str,
    difficulty: str,
    country: Optional[str],
    limit: int,
    exam_mode: bool,
    negative_marking: bool,
    reasoning_only: bool = False,
    tone: str = "exam",
) -> QuizResponse:
    """Shared implementation for GET and POST /quiz/generate."""
    valid_difficulties = ["easy", "medium", "hard"]
    if difficulty.lower() not in valid_difficulties:
        difficulty = "medium"

    topic = category
    if country and country.strip():
        topic = f"{category} ({country})"

    tone_norm = (tone or "exam").strip().lower()
    if tone_norm not in ("exam", "practice", "fun"):
        tone_norm = "exam"

    result = generate_quiz(
        topic=topic,
        num_questions=limit,
        difficulty=difficulty.lower(),
        exam_mode=exam_mode,
        negative_marking=negative_marking,
        reasoning_only_mode=reasoning_only,
        tone=tone_norm,
    )

    questions = [
        Question(
            question=q.question,
            options=q.options,
            correctAnswer=q.correct,
            correctAnswers=q.correctAnswers,
            sourceLabel=q.sourceLabel,
            sourceYear=q.sourceYear,
        )
        for q in result.questions
    ]

    return QuizResponse(
        category=category,
        difficulty=difficulty,
        questions=questions,
    )


@app.get("/quiz/generate", response_model=QuizResponse)
async def generate_quiz_endpoint(
    category: str = Query(
        default="General Knowledge",
        description="Quiz topic/category"
    ),
    difficulty: str = Query(
        default="medium",
        description="Difficulty level: easy, medium, hard"
    ),
    country: Optional[str] = Query(
        default=None,
        description="Country context (optional, for region-specific questions)"
    ),
    limit: int = Query(
        default=10,
        ge=1,
        le=50,
        description="Number of questions to generate"
    ),
    exam_mode: bool = Query(
        default=False,
        alias="examMode",
        description="Use stricter exam-style prompts (Indian competitive MCQs)"
    ),
    negative_marking: bool = Query(
        default=False,
        alias="negativeMarkingRequested",
        description="Prompt tuned when negative marking is requested"
    ),
    reasoning_only: bool = Query(
        default=False,
        alias="reasoningOnly",
        description="If true, generate aptitude/reasoning-only items (explicit opt-in)",
    ),
    tone: str = Query(
        default="exam",
        description="Stem style: exam | practice | fun",
    ),
):
    """
    Generate quiz questions using AI (GET — fine for short categories).

    For long topic prompts (static / daily / multiplayer), the Java backend uses POST instead.
    """
    try:
        return _generate_quiz_sync(
            category, difficulty, country, limit, exam_mode, negative_marking, reasoning_only, tone
        )
    except Exception as e:
        print(f"Error generating quiz: {e}")
        traceback.print_exc()
        raise HTTPException(
            status_code=500,
            detail=f"Failed to generate quiz: {str(e)}"
        )


@app.post("/quiz/generate", response_model=QuizResponse)
async def generate_quiz_post(body: GenerateQuizBody):
    """
    Same as GET /quiz/generate but category and flags in JSON body.
    Use this for long prompts so URLs are not limited by proxies (e.g. Railway).
    """
    try:
        return _generate_quiz_sync(
            body.category,
            body.difficulty,
            body.country,
            body.limit,
            body.exam_mode,
            body.negative_marking_requested,
            body.reasoning_only,
            body.tone,
        )
    except Exception as e:
        print(f"Error generating quiz (POST): {e}")
        traceback.print_exc()
        raise HTTPException(
            status_code=500,
            detail=f"Failed to generate quiz: {str(e)}"
        )


@app.post("/quiz/generate-from-text", response_model=QuizResponse)
async def generate_from_text_endpoint(body: GenerateFromTextRequest):
    """
    Generate quiz questions from arbitrary text (e.g. PDF content).
    Used by backend when user uploads a PDF for custom quiz.
    """
    try:
        result = generate_quiz_from_text(
            text_content=body.text,
            num_questions=body.num_questions,
            difficulty=body.difficulty
        )
        questions = [
            Question(
                question=q.question,
                options=q.options,
                correctAnswer=q.correct,
                correctAnswers=q.correctAnswers,
                sourceLabel=q.sourceLabel,
                sourceYear=q.sourceYear,
            )
            for q in result.questions
        ]
        return QuizResponse(
            category=result.category,
            difficulty=result.difficulty,
            questions=questions
        )
    except Exception as e:
        print(f"Error generating quiz from text: {e}")
        raise HTTPException(
            status_code=500,
            detail=f"Failed to generate quiz: {str(e)}"
        )


@app.post("/quiz/generate-custom")
async def generate_custom_quiz(
    topic: str = Query(..., description="Custom topic or prompt"),
    num_questions: int = Query(default=10, ge=1, le=50),
    difficulty: str = Query(default="medium")
):
    """
    Generate quiz from a custom topic/prompt.
    Useful for future PDF/document-based quiz generation.
    """
    try:
        result = generate_quiz(
            topic=topic,
            num_questions=num_questions,
            difficulty=difficulty.lower(),
            reasoning_only_mode=False,
            tone="exam",
        )

        questions = [
            Question(
                question=q.question,
                options=q.options,
                correctAnswer=q.correct,
                correctAnswers=q.correctAnswers,
                sourceLabel=q.sourceLabel,
                sourceYear=q.sourceYear,
            )
            for q in result.questions
        ]
        
        return QuizResponse(
            category=topic,
            difficulty=difficulty,
            questions=questions
        )
        
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail=f"Failed to generate custom quiz: {str(e)}"
        )


if __name__ == "__main__":
    import uvicorn
    
    host = os.getenv("HOST", "0.0.0.0")
    port = int(os.getenv("PORT", "8000"))
    
    print(f"Starting Quizly Quiz Generator on {host}:{port}")
    uvicorn.run(app, host=host, port=port)
