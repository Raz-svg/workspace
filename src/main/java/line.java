import java.util.ArrayList;

// Tracks line-start offsets in GapBuffer for fast offset <-> (line, column) lookup.
public class line {

    private ArrayList<Integer> lineStarts;
    private GapBuffer buffer;

    public line(GapBuffer buffer){
        this.buffer = buffer;
        this.lineStarts = new ArrayList<>();
        this.buffer.setLineTracker(this);
        rebuild();
    }

    public void rebuild(){
        lineStarts.clear();
        lineStarts.add(0);
        for(int i = 0; i < buffer.length(); i++){
            if(buffer.charAt(i) == '\n'){
                lineStarts.add(i + 1);
            }
        }
    }

    public void onInsert(int pos, char c){
        int lineIndex = getLineAtOffset(pos);
        shiftLinesFrom(lineIndex + 1, 1);
        if(c == '\n'){
            lineStarts.add(lineIndex + 1, pos + 1);
        }
    }

    public void onDelete(int pos, char deletedChar){
        int lineIndex = getLineAtOffset(pos);
        if(deletedChar == '\n' && lineIndex + 1 < lineStarts.size()){
            lineStarts.remove(lineIndex + 1);
        }
        shiftLinesFrom(lineIndex + 1, -1);
    }

    // Binary search for the largest lineStart <= offset.
    public int getLineAtOffset(int offset){
        if(offset < 0 || offset > buffer.length()){
            throw new IndexOutOfBoundsException("Offset out of bounds: " + offset);
        }

        int low = 0;
        int high = lineStarts.size() - 1;
        while(low <= high){
            int mid = low + (high - low) / 2;
            int start = lineStarts.get(mid);
            if(start == offset){
                return mid;
            }
            if(start < offset){
                low = mid + 1;
            }
            else{
                high = mid - 1;
            }
        }
        return high;
    }

    public int getLineCount(){
        return lineStarts.size();
    }

    public int getLineStart(int lineIndex){
        checkLineIndex(lineIndex);
        return lineStarts.get(lineIndex);
    }

    public int getLineEnd(int lineIndex){
        checkLineIndex(lineIndex);
        if(lineIndex < lineStarts.size() - 1){
            return lineStarts.get(lineIndex + 1) - 1;
        }
        return buffer.length();
    }

    public int getLineLength(int lineIndex){
        return getLineEnd(lineIndex) - getLineStart(lineIndex);
    }

    public int getColumn(int offset){
        int lineIndex = getLineAtOffset(offset);
        return offset - getLineStart(lineIndex);
    }

    public int getOffset(int lineIndex, int column){
        int start = getLineStart(lineIndex);
        int end = getLineEnd(lineIndex);
        return Math.min(start + Math.max(0, column), end);
    }

    public String getLineText(int lineIndex){
        return buffer.substring(getLineStart(lineIndex), getLineEnd(lineIndex));
    }

    private void shiftLinesFrom(int startLineIndex, int delta){
        for(int i = startLineIndex; i < lineStarts.size(); i++){
            lineStarts.set(i, lineStarts.get(i) + delta);
        }
    }

    private void checkLineIndex(int lineIndex){
        if(lineIndex < 0 || lineIndex >= lineStarts.size()){
            throw new IndexOutOfBoundsException("Line index out of bounds: " + lineIndex);
        }
    }
}
