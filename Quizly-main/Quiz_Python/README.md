# Quizly AI Quiz Generator

AI-powered quiz generation service using LangChain and **OpenAI (ChatGPT)**. Generates questions for both static quizzes and 1v1 multiplayer games.

## Features

- Generate quiz questions on any topic using AI
- Support for multiple difficulty levels (easy, medium, hard)
- Flexible question count (1-50 questions)
- Supports exam-specific topics (NEET, JEE, GATE, UPSC)
- Automatic fallback to mock questions if AI is unavailable (Spring Boot)

## Setup

### 1. Install Dependencies

```bash
cd Quiz_Python
pip install -r requirements.txt
```

### 2. Configure Environment

Create a `.env` file in `Quiz_Python` and set your OpenAI API key:

```env
OPENAI_API_KEY=sk-...
```

Optional — model override (default is **`gpt-4o-mini`**, good balance of cost and quality):

```env
OPENAI_CHAT_MODEL=gpt-4o-mini
```

Other examples: `gpt-4o`, `gpt-4-turbo`. Use names from [OpenAI models](https://platform.openai.com/docs/models).

### 3. Get API Key

**OpenAI:**
1. Go to https://platform.openai.com/api-keys
2. Create a secret key
3. Add it to `.env` as `OPENAI_API_KEY=sk-...`

### 4. Run the Service

```bash
python main.py
```

The service will start on `http://localhost:8000`

## API Endpoints

### Health Check
```
GET /
```

### Get Supported Topics
```
GET /topics
```

### Generate Quiz (Main Endpoint)

- **GET** `/quiz/generate?category=Physics&difficulty=medium&limit=10` — short categories only
- **POST** `/quiz/generate` with JSON body — preferred for long topic prompts (used by Java backend)

Parameters:
- `category` (string): Quiz topic or full prompt
- `difficulty` (string): "easy", "medium", or "hard"
- `limit` (int): Number of questions (1-50)
- `country` (string, optional): Country context for region-specific questions

Response:
```json
{
  "category": "Physics",
  "difficulty": "medium",
  "questions": [
    {
      "question": "What is the SI unit of force?",
      "options": ["Joule", "Newton", "Watt", "Pascal"],
      "correctAnswer": 1
    }
  ]
}
```

### Generate Custom Quiz
```
POST /quiz/generate-custom?topic=Your+Topic&num_questions=10&difficulty=medium
```

## Supported Topics

- General Knowledge
- Science
- History
- Geography
- Sports
- Entertainment
- Technology
- Mathematics
- Physics
- Chemistry
- Biology
- Computer Science
- NEET_UG
- JEE
- GATE
- UPSC
- Literature
- Art
- Music
- Movies
- Current Affairs

## Integration with Spring Boot Backend

The backend is configured to call this service. Ensure:

1. This Python service is running on `http://127.0.0.1:8000` (or your Railway internal URL)
2. In `application.properties`:
   ```properties
   quiz.python.enabled=true
   quiz.python.url=http://127.0.0.1:8000
   quiz.python.timeout=180
   ```

## Testing

Test the quiz generator directly:

```bash
python quiz_generator.py
```

Or test the API:

```bash
curl "http://localhost:8000/quiz/generate?category=Physics&limit=5"
```

## Troubleshooting

### "AI quiz service unavailable"
- Ensure the Python service is running
- Check that `OPENAI_API_KEY` is set and billing is enabled on your OpenAI account if required
- The backend will automatically fall back to mock questions

### "Failed to parse LLM response"
- This can happen occasionally with AI responses
- The system may fall back to mock questions

### Connection refused
- Make sure the Python service is running on the correct port
- Check firewall settings

### Rate limits / quota
- OpenAI returns HTTP errors; check logs and [usage limits](https://platform.openai.com/settings/organization/limits)
