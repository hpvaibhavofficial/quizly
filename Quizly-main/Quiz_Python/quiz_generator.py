"""
Quiz Generator Service using LangChain
Generates quiz questions for both static quizzes and 1v1 multiplayer games.
"""

import os
import json
import re
from typing import List, Optional
from dotenv import load_dotenv
from langchain_core.prompts import ChatPromptTemplate
from langchain_openai import ChatOpenAI
from pydantic import BaseModel, Field


# Load .env from the same folder as this file (Quiz_Python)
_load_env_path = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".env")
load_dotenv(_load_env_path)


class QuizQuestion(BaseModel):
    """Schema for a single quiz question"""
    question: str = Field(description="The question text")
    options: List[str] = Field(description="List of 4 answer options")
    correct: int = Field(0, description="Index of the correct answer (0-3) when exactly one is correct")
    correctAnswers: Optional[List[int]] = Field(
        None,
        description="When more than one option is correct, list indices 0-3. Omit for single-answer.",
    )
    sourceLabel: Optional[str] = Field(None, description="Optional PYQ / source line for verified items only")
    sourceYear: Optional[int] = Field(None, description="Optional exam year only when verifiable")


class QuizResponse(BaseModel):
    """Schema for the complete quiz response"""
    category: str = Field(description="The quiz category/topic")
    difficulty: str = Field(description="Difficulty level")
    questions: List[QuizQuestion] = Field(description="List of quiz questions")


def get_llm() -> ChatOpenAI:
    """OpenAI ChatGPT via LangChain; key from OPENAI_API_KEY (optional: OPENAI_CHAT_MODEL)."""
    api_key = os.getenv("OPENAI_API_KEY", "").strip()
    if not api_key:
        raise ValueError(
            "OPENAI_API_KEY is not set. Add OPENAI_API_KEY=sk-... to Quiz_Python/.env "
            "(create a key at https://platform.openai.com/api-keys)"
        )
    model = (os.getenv("OPENAI_CHAT_MODEL", "gpt-4o-mini") or "gpt-4o-mini").strip()
    return ChatOpenAI(
        model=model,
        temperature=0.45,
        api_key=api_key,
    )


# Stopwords for near-duplicate detection on question stems
_STOPWORDS = frozenset(
    "the a an is are was were be been being what which who whom whose this that these those "
    "following true false about with and or for of to in on at as by from than then not no yes "
    "each every all any some can could should would will shall may might must do does did have has had "
    "how why when where there their they them it its if into out up so such".split()
)


def _normalize_stem(text: str) -> str:
    s = re.sub(r"[^\w\s]", " ", (text or "").lower())
    return re.sub(r"\s+", " ", s).strip()


def _stem_word_set(text: str) -> frozenset:
    words = [w for w in _normalize_stem(text).split() if len(w) > 2 and w not in _STOPWORDS]
    return frozenset(words)


def _jaccard(a: frozenset, b: frozenset) -> float:
    if not a or not b:
        return 0.0
    inter = len(a & b)
    union = len(a | b)
    return inter / union if union else 0.0


def dedupe_quiz_questions(questions: List[QuizQuestion], similarity_threshold: float = 0.62) -> List[QuizQuestion]:
    """
    Drop exact duplicates and near-duplicates (overlapping stems / same fact rephrased).
    Keeps first occurrence order.
    """
    seen_norm: List[str] = []
    seen_sets: List[frozenset] = []
    out: List[QuizQuestion] = []
    for q in questions:
        stem = (q.question or "").strip()
        norm = _normalize_stem(stem)
        if not norm or len(norm) < 12:
            continue
        if norm in seen_norm:
            continue
        wset = _stem_word_set(stem)
        if len(wset) >= 4 and any(_jaccard(wset, prev) >= similarity_threshold for prev in seen_sets):
            continue
        seen_norm.append(norm)
        seen_sets.append(wset)
        out.append(q)
    return out


QUIZ_PROMPT_TEMPLATE = """You are an expert item writer for Indian competitive and board exams (NEET, JEE, GATE, UPSC-style MCQs, SSC, banking, state PSC, CBSE/ICSE objective papers).

Generate exactly {num_questions} multiple-choice questions strictly about this scope: {topic}

SCOPE (critical):
- Every question MUST test the stated exam, subject, and syllabus in the scope above. Do NOT replace the topic with generic aptitude, puzzles, or "reasoning" drills unless the scope itself is explicitly only aptitude/reasoning.
- Do NOT mention a specific past exam year (e.g. "GATE 2022") in the question stem unless that year is explicitly given in the scope text. For normal AI-generated items, do not invent PYQ attribution.

{exam_instructions}{tone_block}STYLE (real exam pattern — apply even if the topic is broad):
- Stem: clear, formal English (or exam-appropriate tone); one complete thought; no fluff, jokes, or chatty phrasing.
- Prefer stems like real papers: direct question, "Which of the following…", "The correct statement is…", numerical MCQs where the topic allows, short scenarios only when typical for that exam.
- Four options only; grammatically parallel; similar length where possible; plausible distractors (common misconceptions, close values), not absurd or joke answers.
- Do NOT repeat the same concept, definition, formula, or fact in different wording across questions — each item must test a DISTINCT subtopic or skill.
- Do NOT output two questions that are trivial paraphrases of each other.

STRUCTURE:
- Each question must have exactly 4 options in the JSON array "options".
- Most items: exactly ONE correct option → use "correct" as index 0-3 only.
- About 15-25% of items: "select all that apply" → use "correctAnswers": [indices], and you may set "correct" to the smallest index in that list for compatibility.

DIFFICULTY: {difficulty} (calibrate like a real paper at that level, not trivia.)

UNIQUENESS (critical):
- Before finishing, mentally verify all {num_questions} stems are unique in meaning; if any overlap, replace overlapping items.

ATTRIBUTION (optional JSON fields per item — usually OMIT both):
- "sourceLabel": short string only for verified previous-year items supplied in scope (e.g. "PYQ · GATE CS").
- "sourceYear": integer year only when the scope explicitly names that paper/year.
- For typical AI-generated questions without a verified PYQ in the prompt, omit "sourceLabel" and "sourceYear" entirely (do not guess years).

Return ONLY a valid JSON array with this exact structure (no markdown, no explanation):
[
  {{
    "question": "Question text here?",
    "options": ["Option A", "Option B", "Option C", "Option D"],
    "correct": 0
  }},
  {{
    "question": "Select all that apply:",
    "options": ["Option A", "Option B", "Option C", "Option D"],
    "correctAnswers": [0, 2]
  }}
]

Generate the questions now:"""


def _tone_block(tone: str) -> str:
    t = (tone or "exam").strip().lower()
    if t == "fun":
        return (
            "TONE — FUN / ENGAGING:\n"
            "- Stems can be slightly shorter and friendlier; one light hook is OK if the MCQ stays fair and unambiguous.\n"
            "- Still four serious options; no joke distractors.\n\n"
        )
    if t == "practice":
        return (
            "TONE — PRACTICE:\n"
            "- Clear, encouraging wording; still exam-fair stems and distractors.\n\n"
        )
    return ""


def _exam_mode_instructions(exam_mode: bool, negative_marking: bool) -> str:
    """Stricter lines when the client requests exam mode / negative marking."""
    if not exam_mode and not negative_marking:
        return ""
    lines = []
    if exam_mode:
        lines.extend(
            [
                "STRICT EXAM MODE (extra):",
                "- Match the rigour of the stated exam in the topic (e.g. NEET/JEE/GATE): precise facts, units, standard nomenclature.",
                "- No “all of the above” / “none of the above” unless that style is explicit in the topic.",
                "- Avoid giveaway words in the stem; difficulty should come from the concept, not trick wording.",
                "",
            ]
        )
    if negative_marking:
        lines.extend(
            [
                "- Negative-marking style: every distractor should tempt a partially-prepared candidate; one option still unambiguously best.",
                "",
            ]
        )
    return "\n".join(lines)


QUIZ_FROM_TEXT_PROMPT_TEMPLATE = """You are an expert item writer for competitive exam MCQs. Based ONLY on the text below, generate exactly {num_questions} questions.

Requirements:
- Questions must be grounded ONLY in the provided text; do not invent facts not supported by the passage.
- Exam-style stems: formal, clear, like SSC/banking/PSC reading-comprehension or syllabus MCQs — not casual trivia.
- Each question: exactly 4 options; parallel wording where possible; plausible wrong options.
- Most: single correct answer → "correct": 0-3. Some items (15-25%): multiple correct → "correctAnswers": [indices].
- Each question must test a different fact or idea from the text — NO duplicate or near-duplicate questions (no rephrasing the same sentence).

Text content:
---
{text_content}
---

Number of questions: {num_questions}
Difficulty: {difficulty}

Return ONLY a valid JSON array with this exact structure (no markdown, no explanation):
[
  {{
    "question": "Question text here?",
    "options": ["Option A", "Option B", "Option C", "Option D"],
    "correct": 0
  }}
]

The "correct" field should be the index (0-3) of the correct answer when single-select.

Return ONLY the JSON array. Generate the questions now:"""


def clean_json_response(response_text: str) -> str:
    """Clean the LLM response to extract valid JSON"""
    text = response_text.strip()
    
    if text.startswith("```json"):
        text = text[7:]
    elif text.startswith("```"):
        text = text[3:]
    
    if text.endswith("```"):
        text = text[:-3]
    
    text = text.strip()
    
    start_idx = text.find('[')
    end_idx = text.rfind(']')
    
    if start_idx != -1 and end_idx != -1:
        text = text[start_idx:end_idx + 1]
    
    return text


def generate_quiz(
    topic: str,
    num_questions: int = 10,
    difficulty: str = "medium",
    exam_mode: bool = False,
    negative_marking: bool = False,
    reasoning_only_mode: bool = False,
    tone: str = "exam",
) -> QuizResponse:
    """
    Generate a quiz using LangChain and OpenAI (ChatGPT).

    Args:
        topic: The quiz topic/category (long prompts supported).
        reasoning_only_mode: If True, scope is aptitude reasoning only (explicit opt-in).
        tone: "exam" | "practice" | "fun" — steers stem style.
    """
    llm = get_llm()

    topic_display = topic.replace("_", " ")
    # Narrow trigger: only when client explicitly requests aptitude-reasoning only.
    # Do NOT use substring matching on "reasoning"/"logic" — that broke GATE CS, SSC, Banking, etc.
    if reasoning_only_mode:
        topic_display = (
            "Reasoning and Aptitude ONLY: short puzzles, number/letter sequences, "
            "analogies, pattern completion, coding-decoding, syllogisms, directions, "
            "blood relations, data sufficiency, and logical deduction typical of SSC/banking Tier-I. "
            "Do not substitute physics, chemistry, or unrelated subjects."
        )
    elif (topic_display.strip().replace(" ", "_").upper() == "REASONING_LOGIC"
          or topic_display.strip().upper() == "REASONING LOGIC"):
        topic_display = (
            "Reasoning and Logic: short puzzles, number/letter sequences, "
            "analogies, pattern completion, and logical deduction (who is lying, "
            "what comes next, odd one out, etc.)"
        )

    exam_instructions = _exam_mode_instructions(exam_mode, negative_marking)
    tone_block = _tone_block(tone)

    prompt = ChatPromptTemplate.from_template(QUIZ_PROMPT_TEMPLATE)

    chain = prompt | llm

    result = chain.invoke({
        "topic": topic_display,
        "num_questions": num_questions,
        "difficulty": difficulty,
        "exam_instructions": exam_instructions,
        "tone_block": tone_block,
    })
    
    response_text = result.content if hasattr(result, 'content') else str(result)
    
    cleaned_json = clean_json_response(response_text)
    
    try:
        questions_data = json.loads(cleaned_json)
    except json.JSONDecodeError as e:
        print(f"JSON Parse Error: {e}")
        print(f"Raw response: {response_text}")
        print(f"Cleaned response: {cleaned_json}")
        raise ValueError(f"Failed to parse LLM response as JSON: {e}")
    
    questions = []
    for q in questions_data:
        if len(q.get("options", [])) != 4:
            continue
            
        sl = q.get("sourceLabel")
        sy = q.get("sourceYear")
        src_label = sl.strip() if isinstance(sl, str) and sl.strip() else None
        src_year = int(sy) if isinstance(sy, int) else None
        if src_year is None and sy is not None:
            try:
                src_year = int(sy)
            except (TypeError, ValueError):
                src_year = None

        ca_raw = q.get("correctAnswers")
        if isinstance(ca_raw, list) and len(ca_raw) > 1:
            ca = [i for i in ca_raw if isinstance(i, int) and 0 <= i <= 3]
            ca = sorted(set(ca))
            if len(ca) > 1:
                questions.append(
                    QuizQuestion(
                        question=q["question"],
                        options=q["options"],
                        correct=ca[0],
                        correctAnswers=ca,
                        sourceLabel=src_label,
                        sourceYear=src_year,
                    )
                )
                continue

        correct_idx = q.get("correct", 0)
        if not isinstance(correct_idx, int) or correct_idx < 0 or correct_idx > 3:
            correct_idx = 0

        questions.append(
            QuizQuestion(
                question=q["question"],
                options=q["options"],
                correct=correct_idx,
                sourceLabel=src_label,
                sourceYear=src_year,
            )
        )

    questions = dedupe_quiz_questions(questions)
    if len(questions) < num_questions:
        print(f"Warning: After de-duplication, {len(questions)} questions (requested {num_questions})")

    return QuizResponse(
        category=topic,
        difficulty=difficulty,
        questions=questions[:num_questions]
    )


def generate_quiz_from_text(
    text_content: str,
    num_questions: int = 10,
    difficulty: str = "medium"
) -> QuizResponse:
    """
    Generate a quiz from arbitrary text (e.g. extracted from a PDF).

    Args:
        text_content: The source text to base questions on
        num_questions: Number of questions to generate
        difficulty: "easy", "medium", or "hard"

    Returns:
        QuizResponse with generated questions
    """
    if not text_content or not text_content.strip():
        raise ValueError("Text content is empty")
    # Truncate very long text to avoid token limits (keep first ~12k chars)
    content = text_content.strip()[:12000]
    llm = get_llm()
    prompt = ChatPromptTemplate.from_template(QUIZ_FROM_TEXT_PROMPT_TEMPLATE)
    chain = prompt | llm
    result = chain.invoke({
        "text_content": content,
        "num_questions": num_questions,
        "difficulty": difficulty
    })
    response_text = result.content if hasattr(result, 'content') else str(result)
    cleaned_json = clean_json_response(response_text)
    try:
        questions_data = json.loads(cleaned_json)
    except json.JSONDecodeError as e:
        raise ValueError(f"Failed to parse LLM response as JSON: {e}")
    questions = []
    for q in questions_data:
        if len(q.get("options", [])) != 4:
            continue
        sl = q.get("sourceLabel")
        sy = q.get("sourceYear")
        src_label = sl.strip() if isinstance(sl, str) and sl.strip() else None
        src_year = None
        if isinstance(sy, int):
            src_year = sy
        elif sy is not None:
            try:
                src_year = int(sy)
            except (TypeError, ValueError):
                src_year = None
        ca_raw = q.get("correctAnswers")
        if isinstance(ca_raw, list) and len(ca_raw) > 1:
            ca = [i for i in ca_raw if isinstance(i, int) and 0 <= i <= 3]
            ca = sorted(set(ca))
            if len(ca) > 1:
                questions.append(
                    QuizQuestion(
                        question=q["question"],
                        options=q["options"],
                        correct=ca[0],
                        correctAnswers=ca,
                        sourceLabel=src_label,
                        sourceYear=src_year,
                    )
                )
                continue

        correct_idx = q.get("correct", 0)
        if not isinstance(correct_idx, int) or correct_idx < 0 or correct_idx > 3:
            correct_idx = 0
        questions.append(
            QuizQuestion(
                question=q["question"],
                options=q["options"],
                correct=correct_idx,
                sourceLabel=src_label,
                sourceYear=src_year,
            )
        )

    questions = dedupe_quiz_questions(questions)
    if len(questions) < min(num_questions, 1):
        raise ValueError(f"Could only generate {len(questions)} valid questions after de-duplication")
    if len(questions) < num_questions:
        print(f"Warning: From-text quiz has {len(questions)} unique questions (requested {num_questions})")

    return QuizResponse(
        category="From PDF",
        difficulty=difficulty,
        questions=questions[:num_questions]
    )


if __name__ == "__main__":
    print("Testing Quiz Generator...")
    
    try:
        quiz = generate_quiz(
            topic="General Knowledge",
            num_questions=3,
            difficulty="medium"
        )
        
        print(f"\nGenerated Quiz:")
        print(f"Category: {quiz.category}")
        print(f"Difficulty: {quiz.difficulty}")
        print(f"Questions: {len(quiz.questions)}")
        
        for i, q in enumerate(quiz.questions, 1):
            print(f"\n{i}. {q.question}")
            for j, opt in enumerate(q.options):
                marker = "✓" if j == q.correct else " "
                print(f"   [{marker}] {opt}")
                
    except Exception as e:
        print(f"Error: {e}")
