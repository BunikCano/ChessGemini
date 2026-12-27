#include <jni.h>
#include <string>
#include <vector>
#include <sstream>
#include <algorithm>
#include <cctype>
#include <cmath>

struct Move {
    int r1, c1, r2, c2;
};

struct Board {
    char grid[8][8]{};
    bool whiteToMove = true;

    void loadFen(const std::string& fen) {
        std::istringstream iss(fen);
        std::string placement, turn;
        iss >> placement >> turn;
        int r = 0, c = 0;
        for (char ch : placement) {
            if (ch == '/') {
                r++;
                c = 0;
            } else if (std::isdigit(static_cast<unsigned char>(ch))) {
                int empty = ch - '0';
                for (int i = 0; i < empty && c < 8; i++) grid[r][c++] = '.';
            } else if (r < 8 && c < 8) {
                grid[r][c++] = ch;
            }
        }
        whiteToMove = (turn != "b");
    }

    static bool isWhite(char p) { return p >= 'A' && p <= 'Z'; }
    static bool isBlack(char p) { return p >= 'a' && p <= 'z'; }

    static int pieceValue(char p) {
        switch (std::tolower(static_cast<unsigned char>(p))) {
            case 'p': return 100;
            case 'n': return 320;
            case 'b': return 330;
            case 'r': return 500;
            case 'q': return 900;
            case 'k': return 20000;
            default: return 0;
        }
    }

    int evaluate() const {
        int score = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                char p = grid[r][c];
                if (p == '.') continue;
                int val = pieceValue(p);
                // Merkez kontrolü bonusu
                int centerBonus = (3 - std::abs(r - 3.5)) + (3 - std::abs(c - 3.5));
                val += centerBonus * 6;
                score += isWhite(p) ? val : -val;
            }
        }
        return whiteToMove ? score : -score;
    }

    bool inside(int r, int c) const { return r >= 0 && r < 8 && c >= 0 && c < 8; }

    void addSlide(std::vector<Move>& moves, int r, int c, int dr, int dc, bool white) const {
        int nr = r + dr, nc = c + dc;
        while (inside(nr, nc)) {
            char t = grid[nr][nc];
            if (t == '.') {
                moves.push_back({r, c, nr, nc});
            } else {
                if (isWhite(t) != white) moves.push_back({r, c, nr, nc});
                break;
            }
            nr += dr;
            nc += dc;
        }
    }

    std::vector<Move> generateMoves() const {
        std::vector<Move> moves;
        moves.reserve(48);
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                char p = grid[r][c];
                if (p == '.') continue;
                bool w = isWhite(p);
                if (w != whiteToMove) continue;
                char lp = static_cast<char>(std::tolower(static_cast<unsigned char>(p)));

                if (lp == 'p') {
                    int dir = w ? -1 : 1;
                    int startRow = w ? 6 : 1;
                    if (inside(r + dir, c) && grid[r + dir][c] == '.') {
                        moves.push_back({r, c, r + dir, c});
                        if (r == startRow && inside(r + 2 * dir, c) && grid[r + 2 * dir][c] == '.') {
                            moves.push_back({r, c, r + 2 * dir, c});
                        }
                    }
                    for (int dc : {-1, 1}) {
                        int nr = r + dir, nc = c + dc;
                        if (inside(nr, nc) && grid[nr][nc] != '.' && isWhite(grid[nr][nc]) != w) {
                            moves.push_back({r, c, nr, nc});
                        }
                    }
                } else if (lp == 'n') {
                    static const int dr[8] = {-2,-2,-1,-1,1,1,2,2};
                    static const int dc[8] = {-1,1,-2,2,-2,2,-1,1};
                    for (int i = 0; i < 8; i++) {
                        int nr = r + dr[i], nc = c + dc[i];
                        if (!inside(nr, nc)) continue;
                        if (grid[nr][nc] == '.' || isWhite(grid[nr][nc]) != w) {
                            moves.push_back({r, c, nr, nc});
                        }
                    }
                } else if (lp == 'b' || lp == 'q') {
                    addSlide(moves, r, c, 1, 1, w);
                    addSlide(moves, r, c, 1, -1, w);
                    addSlide(moves, r, c, -1, 1, w);
                    addSlide(moves, r, c, -1, -1, w);
                }
                if (lp == 'r' || lp == 'q') {
                    addSlide(moves, r, c, 1, 0, w);
                    addSlide(moves, r, c, -1, 0, w);
                    addSlide(moves, r, c, 0, 1, w);
                    addSlide(moves, r, c, 0, -1, w);
                } else if (lp == 'k') {
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int dc = -1; dc <= 1; dc++) {
                            if (dr == 0 && dc == 0) continue;
                            int nr = r + dr, nc = c + dc;
                            if (!inside(nr, nc)) continue;
                            if (grid[nr][nc] == '.' || isWhite(grid[nr][nc]) != w) {
                                moves.push_back({r, c, nr, nc});
                            }
                        }
                    }
                }
            }
        }
        return moves;
    }

    char makeMove(const Move& m) {
        char captured = grid[m.r2][m.c2];
        grid[m.r2][m.c2] = grid[m.r1][m.c1];
        grid[m.r1][m.c1] = '.';
        whiteToMove = !whiteToMove;
        return captured;
    }

    void undoMove(const Move& m, char captured) {
        whiteToMove = !whiteToMove;
        grid[m.r1][m.c1] = grid[m.r2][m.c2];
        grid[m.r2][m.c2] = captured;
    }
};

static int negamax(Board& b, int depth, int alpha, int beta) {
    if (depth == 0) return b.evaluate();
    auto moves = b.generateMoves();
    if (moves.empty()) return -10000;

    int best = -100000;
    for (const auto& m : moves) {
        char cap = b.makeMove(m);
        int score = -negamax(b, depth - 1, -beta, -alpha);
        b.undoMove(m, cap);
        if (score > best) best = score;
        if (score > alpha) alpha = score;
        if (alpha >= beta) break;
    }
    return best;
}

static std::string moveToUci(const Move& m) {
    std::string s;
    s += static_cast<char>('a' + m.c1);
    s += static_cast<char>('8' - m.r1);
    s += static_cast<char>('a' + m.c2);
    s += static_cast<char>('8' - m.r2);
    return s;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_chessgemini_engine_EngineBridge_nativeBestMove(
        JNIEnv* env,
        jobject /* thiz */,
        jstring fen_,
        jint depth) {
    const char* raw = env->GetStringUTFChars(fen_, nullptr);
    std::string fen(raw ? raw : "");
    if (raw) env->ReleaseStringUTFChars(fen_, raw);

    Board b;
    b.loadFen(fen);
    auto moves = b.generateMoves();
    if (moves.empty()) return env->NewStringUTF("");

    int searchDepth = std::clamp(static_cast<int>(depth), 1, 4);
    Move bestMove = moves[0];
    int bestScore = -100000;

    for (const auto& m : moves) {
        char cap = b.makeMove(m);
        int score = -negamax(b, searchDepth - 1, -100000, 100000);
        b.undoMove(m, cap);
        if (score > bestScore) {
            bestScore = score;
            bestMove = m;
        }
    }
    return env->NewStringUTF(moveToUci(bestMove).c_str());
}
