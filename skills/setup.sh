#!/bin/bash
# Setup AI Skills for this repository
# Configures AI coding assistants that follow agentskills.io standard:
#   - Cursor: .cursor/skills/ symlink
#   - Kiro: .kiro/skills/ symlink
#   - OpenCode: .opencode/skills/ symlink
#   - Android Studio Agent Mode: .agent/skills/ symlink
#   - Gemini CLI: .gemini/skills/ symlink + GEMINI.md copies
#   - GitHub Copilot: .github/copilot-instructions.md copy
#   - Claude Code: .claude/skills/ symlink + CLAUDE.md (@AGENTS.md import)
#   - Codex (OpenAI): .codex/skills/ symlink (reads AGENTS.md natively)
#
# Usage:
#   ./setup.sh              # Interactive mode (select AI assistants)
#   ./setup.sh --all        # Configure all AI assistants
#   ./setup.sh --opencode   # Configure only OpenCode

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(dirname "$SCRIPT_DIR")"
SKILLS_SOURCE="$SCRIPT_DIR"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
BOLD='\033[1m'
NC='\033[0m' # No Color

# Selection flags
SETUP_CURSOR=false
SETUP_KIRO=false
SETUP_OPENCODE=false
SETUP_ANDROID_STUDIO=false
SETUP_GEMINI=false
SETUP_COPILOT=false
SETUP_CLAUDE=false
SETUP_CODEX=false

# =============================================================================
# HELPER FUNCTIONS
# =============================================================================

show_help() {
    echo "Usage: $0 [OPTIONS]"
    echo ""
    echo "Configure AI coding assistants for this repository."
    echo "AGENTS.md stays canonical; assistant-specific files are compatibility or derived artifacts."
    echo ""
    echo "Options:"
    echo "  --all       Configure all AI assistants"
    echo "  --cursor    Configure Cursor (.cursor/skills/ + legacy .cursorrules pointer)"
    echo "  --kiro      Configure Kiro"
    echo "  --opencode  Configure OpenCode"
    echo "  --android-studio, --as"
    echo "              Configure Android Studio Agent Mode (.agent/skills/ derived from skills/)"
    echo "  --gemini    Configure Gemini CLI (.gemini/skills/ + GEMINI.md)"
    echo "  --copilot   Configure GitHub Copilot"
    echo "  --claude    Configure Claude Code (.claude/skills/ + CLAUDE.md @AGENTS.md import)"
    echo "  --codex     Configure Codex (.codex/skills/; reads AGENTS.md natively)"
    echo "  --help      Show this help message"
    echo ""
    echo "If no options provided, runs in interactive mode."
}

show_menu() {
    echo -e "${BOLD}Which AI assistants do you use?${NC}"
    echo -e "${CYAN}(Use numbers to toggle, Enter to confirm)${NC}"
    echo ""

    local options=("Cursor" "Kiro" "OpenCode" "Android Studio" "Gemini CLI" "Copilot" "Claude" "Codex")
    local selected=(false false true false false false false false)  # OpenCode selected by default

    local done=false
    while [ "$done" = false ]; do
        for i in "${!options[@]}"; do
            if [ "${selected[$i]}" = true ]; then
                echo -e "  ${GREEN}[x]${NC} $((i+1)). ${options[$i]}"
            else
                echo -e "  [ ] $((i+1)). ${options[$i]}"
            fi
        done
        echo ""
        echo -e "  ${YELLOW}a${NC}. Select all"
        echo -e "  ${YELLOW}n${NC}. Select none"
        echo ""
        echo -n "Toggle (1-8, a, n) or Enter to confirm: "

        read -r choice

        case $choice in
            1) selected[0]=$([ "${selected[0]}" = true ] && echo false || echo true) ;;
            2) selected[1]=$([ "${selected[1]}" = true ] && echo false || echo true) ;;
            3) selected[2]=$([ "${selected[2]}" = true ] && echo false || echo true) ;;
            4) selected[3]=$([ "${selected[3]}" = true ] && echo false || echo true) ;;
            5) selected[4]=$([ "${selected[4]}" = true ] && echo false || echo true) ;;
            6) selected[5]=$([ "${selected[5]}" = true ] && echo false || echo true) ;;
            7) selected[6]=$([ "${selected[6]}" = true ] && echo false || echo true) ;;
            8) selected[7]=$([ "${selected[7]}" = true ] && echo false || echo true) ;;
            a|A) selected=(true true true true true true true true) ;;
            n|N) selected=(false false false false false false false false) ;;
            "") done=true ;;
            *) echo -e "${RED}Invalid option${NC}" ;;
        esac

        if [ "$done" = false ]; then
            # Move cursor up to redraw menu
            echo -en "\033[$((${#options[@]} + 6))A\033[J"
        fi
    done

    SETUP_CURSOR=${selected[0]}
    SETUP_KIRO=${selected[1]}
    SETUP_OPENCODE=${selected[2]}
    SETUP_ANDROID_STUDIO=${selected[3]}
    SETUP_GEMINI=${selected[4]}
    SETUP_COPILOT=${selected[5]}
    SETUP_CLAUDE=${selected[6]}
    SETUP_CODEX=${selected[7]}
}

setup_symlink() {
    local target="$1"
    
    if [ -L "$target" ]; then
        rm -f "$target" 2>/dev/null || rmdir "$target" 2>/dev/null || unlink "$target"
    elif [ -d "$target" ]; then
        mv "$target" "${target}.backup.$(date +%s)"
    fi

    ln -s "$SKILLS_SOURCE" "$target"
}

setup_cursor() {
    local target="$REPO_ROOT/.cursor/skills"
    mkdir -p "$REPO_ROOT/.cursor"
    
    setup_symlink "$target"
    echo -e "${GREEN}  ✓ .cursor/skills -> skills/${NC}"
    echo -e "${BLUE}  ✓ Cursor uses AGENTS.md as canonical guidance; .cursorrules remains legacy compatibility only${NC}"
    echo -e "${BLUE}  ✓ .cursor/rules/ is intentionally not created${NC}"
}

setup_kiro() {
    local target="$REPO_ROOT/.kiro/skills"
    mkdir -p "$REPO_ROOT/.kiro"
    
    setup_symlink "$target"
    echo -e "${GREEN}  ✓ .kiro/skills -> skills/${NC}"
}

setup_opencode() {
    local target="$REPO_ROOT/.opencode/skills"
    mkdir -p "$REPO_ROOT/.opencode"
    
    setup_symlink "$target"
    # Ensure .opencode/.gitignore exists with skills/ entry so git ignores the symlink
    if [ -f "$REPO_ROOT/.opencode/.gitignore" ]; then
        if ! grep -qF "skills" "$REPO_ROOT/.opencode/.gitignore" 2>/dev/null; then
            echo "skills" >> "$REPO_ROOT/.opencode/.gitignore"
        fi
    fi
    echo -e "${GREEN}  ✓ .opencode/skills -> skills/${NC}"
}

setup_android_studio() {
    local target="$REPO_ROOT/.agent/skills"
    mkdir -p "$REPO_ROOT/.agent"

    setup_symlink "$target"
    echo -e "${GREEN}  ✓ .agent/skills -> skills/${NC}"
    echo -e "${BLUE}  ✓ Android Studio reads derived skills from .agent/skills/; AGENTS.md and repo skills/ stay canonical${NC}"
}

cleanup_stale_gemini_md() {
    local removed=0
    local agents_files

    agents_files=$(find "$REPO_ROOT" -name "AGENTS.md" -not -path "*/node_modules/*" -not -path "*/.git/*" 2>/dev/null)

    for agents_file in $agents_files; do
        local agents_dir
        local gemini_file
        agents_dir=$(dirname "$agents_file")
        gemini_file="$agents_dir/GEMINI.md"

        if [ -f "$gemini_file" ]; then
            rm -f "$gemini_file"
            removed=$((removed + 1))
        fi
    done

    if [ "$removed" -gt 0 ]; then
        echo -e "${YELLOW}  ✓ Removed $removed stale GEMINI.md artifact(s) to avoid Android Studio aiexclude conflicts${NC}"
        echo -e "${BLUE}  ✓ Re-run with --gemini too if you want Gemini CLI artifacts restored in the same pass${NC}"
    fi
}

setup_gemini() {
    local target="$REPO_ROOT/.gemini/skills"
    mkdir -p "$REPO_ROOT/.gemini"

    setup_symlink "$target"
    echo -e "${GREEN}  ✓ .gemini/skills -> skills/${NC}"

    # Copy AGENTS.md to GEMINI.md
    copy_agents_md "GEMINI.md"
}

cleanup_stale_claude_md() {
    local removed=0
    local agents_files

    agents_files=$(find "$REPO_ROOT" -name "AGENTS.md" -not -path "*/node_modules/*" -not -path "*/.*/*" 2>/dev/null)

    for agents_file in $agents_files; do
        local agents_dir
        local claude_file
        agents_dir=$(dirname "$agents_file")
        claude_file="$agents_dir/CLAUDE.md"

        if [ -f "$claude_file" ]; then
            rm -f "$claude_file"
            removed=$((removed + 1))
        fi
    done

    if [ "$removed" -gt 0 ]; then
        echo -e "${YELLOW}  ✓ Removed $removed stale CLAUDE.md artifact(s) to avoid Android Studio aiexclude conflicts${NC}"
        echo -e "${BLUE}  ✓ Re-run with --claude too if you want Claude Code artifacts restored in the same pass${NC}"
    fi
}

setup_claude() {
    local target="$REPO_ROOT/.claude/skills"
    mkdir -p "$REPO_ROOT/.claude"

    setup_symlink "$target"
    echo -e "${GREEN}  ✓ .claude/skills -> skills/${NC}"

    # Write CLAUDE.md files that import AGENTS.md (keeps AGENTS.md canonical)
    write_claude_imports
}

setup_codex() {
    local target="$REPO_ROOT/.codex/skills"
    mkdir -p "$REPO_ROOT/.codex"

    setup_symlink "$target"
    echo -e "${GREEN}  ✓ .codex/skills -> skills/${NC}"
    echo -e "${BLUE}  ✓ Codex reads AGENTS.md natively; no derived instruction file is generated${NC}"
}

setup_copilot() {
    if [ -f "$REPO_ROOT/AGENTS.md" ]; then
        mkdir -p "$REPO_ROOT/.github"
        cp "$REPO_ROOT/AGENTS.md" "$REPO_ROOT/.github/copilot-instructions.md"
        echo -e "${GREEN}  ✓ AGENTS.md -> .github/copilot-instructions.md${NC}"
    fi
}

copy_agents_md() {
    local target_name="$1"
    local agents_files
    local count=0

    agents_files=$(find "$REPO_ROOT" -name "AGENTS.md" -not -path "*/node_modules/*" -not -path "*/.git/*" 2>/dev/null)

    for agents_file in $agents_files; do
        local agents_dir
        agents_dir=$(dirname "$agents_file")
        cp "$agents_file" "$agents_dir/$target_name"
        count=$((count + 1))
    done

    echo -e "${GREEN}  ✓ Copied $count AGENTS.md -> $target_name${NC}"
}

write_claude_imports() {
    local agents_files
    local count=0

    # Exclude hidden assistant dirs (e.g. .claude/skills, .gemini/skills) whose
    # linked/copied skills/ would otherwise be traversed and produce duplicates.
    agents_files=$(find "$REPO_ROOT" -name "AGENTS.md" -not -path "*/node_modules/*" -not -path "*/.*/*" 2>/dev/null)

    for agents_file in $agents_files; do
        local agents_dir
        agents_dir=$(dirname "$agents_file")
        printf '@AGENTS.md\n' > "$agents_dir/CLAUDE.md"
        count=$((count + 1))
    done

    echo -e "${GREEN}  ✓ Wrote $count CLAUDE.md (@AGENTS.md import)${NC}"
}

update_gitignore() {
    local gitignore_path="$REPO_ROOT/.gitignore"
    local entries=('# AI Assistant Directories' '.cursor/skills/' '.kiro/skills/' '.opencode/skills/' '.agent/skills/' '.gemini/skills/' 'GEMINI.md' '.github/copilot-instructions.md' '.claude/skills/' 'CLAUDE.md' '.codex/skills/')
    
    if [ -f "$gitignore_path" ]; then
        local added=()
        for entry in "${entries[@]}"; do
            if [ "$entry" = "# AI Assistant Directories" ] || ! grep -qF "$entry" "$gitignore_path" 2>/dev/null; then
                added+=("$entry")
            fi
        done
        
        if [ ${#added[@]} -gt 1 ]; then
            printf '%s\n' "${added[@]}" >> "$gitignore_path"
            echo -e "${GREEN}  ✓ Updated .gitignore with AI assistant entries${NC}"
        else
            echo -e "${GREEN}  ✓ .gitignore already contains AI assistant entries${NC}"
        fi
    else
        printf '%s\n' "${entries[@]}" > "$gitignore_path"
        echo -e "${GREEN}  ✓ Created .gitignore with AI assistant entries${NC}"
    fi
}

# =============================================================================
# PARSE ARGUMENTS
# =============================================================================

while [[ $# -gt 0 ]]; do
    case $1 in
        --all)
            SETUP_CURSOR=true
            SETUP_KIRO=true
            SETUP_OPENCODE=true
            SETUP_ANDROID_STUDIO=true
            SETUP_GEMINI=true
            SETUP_COPILOT=true
            SETUP_CLAUDE=true
            SETUP_CODEX=true
            shift
            ;;
        --cursor)
            SETUP_CURSOR=true
            shift
            ;;
        --kiro)
            SETUP_KIRO=true
            shift
            ;;
        --opencode)
            SETUP_OPENCODE=true
            shift
            ;;
        --android-studio|--as)
            SETUP_ANDROID_STUDIO=true
            shift
            ;;
        --gemini)
            SETUP_GEMINI=true
            shift
            ;;
        --copilot)
            SETUP_COPILOT=true
            shift
            ;;
        --claude)
            SETUP_CLAUDE=true
            shift
            ;;
        --codex)
            SETUP_CODEX=true
            shift
            ;;
        --help|-h)
            show_help
            exit 0
            ;;
        *)
            echo -e "${RED}Unknown option: $1${NC}"
            show_help
            exit 1
            ;;
    esac
done

# =============================================================================
# MAIN
# =============================================================================

echo "🤖 AI Skills Setup"
echo "================="
echo ""

# Count skills
SKILL_COUNT=$(find "$SKILLS_SOURCE" -maxdepth 2 -name "SKILL.md" 2>/dev/null | wc -l | tr -d ' ' || echo "0")

if [ "$SKILL_COUNT" -eq 0 ]; then
    echo -e "${YELLOW}Warning: No skills found in $SKILLS_SOURCE${NC}"
    SKILL_COUNT=0
fi

echo -e "${BLUE}Found $SKILL_COUNT skills to configure${NC}"
echo ""

# Interactive mode if no flags provided
if [ "$SETUP_CURSOR" = false ] && [ "$SETUP_KIRO" = false ] && [ "$SETUP_OPENCODE" = false ] && [ "$SETUP_ANDROID_STUDIO" = false ] && [ "$SETUP_GEMINI" = false ] && [ "$SETUP_COPILOT" = false ] && [ "$SETUP_CLAUDE" = false ] && [ "$SETUP_CODEX" = false ]; then
    show_menu
    echo ""
fi

# Check if at least one selected
if [ "$SETUP_CURSOR" = false ] && [ "$SETUP_KIRO" = false ] && [ "$SETUP_OPENCODE" = false ] && [ "$SETUP_ANDROID_STUDIO" = false ] && [ "$SETUP_GEMINI" = false ] && [ "$SETUP_COPILOT" = false ] && [ "$SETUP_CLAUDE" = false ] && [ "$SETUP_CODEX" = false ]; then
    echo -e "${YELLOW}No AI assistants selected. Nothing to do.${NC}"
    exit 0
fi

# Run selected setups
STEP=1
TOTAL=0
[ "$SETUP_CURSOR" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_KIRO" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_OPENCODE" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_ANDROID_STUDIO" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_GEMINI" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_COPILOT" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_CLAUDE" = true ] && TOTAL=$((TOTAL + 1))
[ "$SETUP_CODEX" = true ] && TOTAL=$((TOTAL + 1))

if [ "$SETUP_CURSOR" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Cursor...${NC}"
    setup_cursor
    STEP=$((STEP + 1))
fi

if [ "$SETUP_KIRO" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Kiro...${NC}"
    setup_kiro
    STEP=$((STEP + 1))
fi

if [ "$SETUP_OPENCODE" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up OpenCode...${NC}"
    setup_opencode
    STEP=$((STEP + 1))
fi

if [ "$SETUP_ANDROID_STUDIO" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Android Studio...${NC}"
    setup_android_studio
    if [ "$SETUP_GEMINI" = false ]; then
        cleanup_stale_gemini_md
    fi
    if [ "$SETUP_CLAUDE" = false ]; then
        cleanup_stale_claude_md
    fi
    STEP=$((STEP + 1))
fi

if [ "$SETUP_GEMINI" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Gemini CLI...${NC}"
    setup_gemini
    STEP=$((STEP + 1))
fi

if [ "$SETUP_COPILOT" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Copilot...${NC}"
    setup_copilot
    STEP=$((STEP + 1))
fi

if [ "$SETUP_CLAUDE" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Claude Code...${NC}"
    setup_claude
    STEP=$((STEP + 1))
fi

if [ "$SETUP_CODEX" = true ]; then
    echo -e "${YELLOW}[$STEP/$TOTAL] Setting up Codex...${NC}"
    setup_codex
    STEP=$((STEP + 1))
fi

# Update .gitignore
echo ""
echo -e "${YELLOW}Updating .gitignore...${NC}"
update_gitignore

# =============================================================================
# SUMMARY
# =============================================================================
echo ""
echo -e "${GREEN}✅ Successfully configured AI skills!${NC}"
echo ""
echo "Configured:"
[ "$SETUP_CURSOR" = true ] && echo "  • Cursor:      .cursor/skills/ + legacy .cursorrules pointer to AGENTS.md"
[ "$SETUP_KIRO" = true ] && echo "  • Kiro:        .kiro/skills/"
[ "$SETUP_OPENCODE" = true ] && echo "  • OpenCode:    .opencode/skills/"
[ "$SETUP_ANDROID_STUDIO" = true ] && echo "  • Android Studio: .agent/skills/ (derived from skills/)"
[ "$SETUP_GEMINI" = true ] && echo "  • Gemini CLI:  .gemini/skills/ + GEMINI.md"
[ "$SETUP_COPILOT" = true ] && echo "  • Copilot:     .github/copilot-instructions.md"
[ "$SETUP_CLAUDE" = true ] && echo "  • Claude:      .claude/skills/ + CLAUDE.md (@AGENTS.md import)"
[ "$SETUP_CODEX" = true ] && echo "  • Codex:       .codex/skills/ (AGENTS.md native)"
echo ""
echo -e "${BLUE}Note: Restart your AI assistant to load the skills.${NC}"
echo -e "${BLUE}      AGENTS.md and repo skills/ remain canonical - edit them, then re-run this script.${NC}"
[ "$SETUP_ANDROID_STUDIO" = true ] && echo -e "${BLUE}      .agent/skills/ is a derived Android Studio artifact; do not edit it directly.${NC}"
[ "$SETUP_ANDROID_STUDIO" = true ] && [ "$SETUP_GEMINI" = false ] && echo -e "${BLUE}      Android Studio-only setup removes generated GEMINI.md artifacts; re-run with --gemini if you still need Gemini CLI files.${NC}"
[ "$SETUP_ANDROID_STUDIO" = true ] && [ "$SETUP_CLAUDE" = false ] && echo -e "${BLUE}      Android Studio-only setup removes generated CLAUDE.md artifacts; re-run with --claude if you still need Claude Code files.${NC}"
[ "$SETUP_CURSOR" = true ] && echo -e "${BLUE}      .cursorrules is legacy compatibility only, and .cursor/rules/ stays absent unless a proven derived need appears.${NC}"
