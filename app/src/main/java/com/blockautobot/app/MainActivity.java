package com.blockautobot.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.view.ViewGroup;
import java.util.ArrayList;

public class MainActivity extends Activity {

    boolean[][] board = new boolean[8][8];
    Button[][] cells = new Button[8][8];
    TextView result;

    int[][][] shapes = {
        {{0,0},{1,0},{1,1},{2,0}},
        {{0,1},{1,0},{1,1},{2,1}},
        {{0,0},{1,0},{2,0},{2,1},{2,2}}
    };

    int bestScore;
    ArrayList<int[]> bestMoves = new ArrayList<>();
    Button calculate;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        ScrollView scroll = new ScrollView(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(30,100,30,80);
        root.setBackgroundColor(Color.parseColor("#101525"));

        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("BLOCK AUTO BOT");
        title.setTextColor(Color.CYAN);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView description = new TextView(this);
        description.setText(
            "\nВерсия 1.0 — расчёт ходов\n" +
            "Нажимай на клетки для изменения поля\n"
        );
        description.setTextColor(Color.WHITE);
        description.setGravity(Gravity.CENTER);
        description.setTextSize(16);
        root.addView(description);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(8);
        grid.setRowCount(8);

        int size =
            (getResources().getDisplayMetrics().widthPixels - 96) / 8;

        for(int r=0;r<8;r++){
            for(int c=0;c<8;c++){
                final int row=r;
                final int col=c;

                Button cell = new Button(this);
                cells[r][c]=cell;

                GridLayout.LayoutParams p =
                    new GridLayout.LayoutParams();

                p.width=size;
                p.height=size;
                p.setMargins(1,1,1,1);

                cell.setMinWidth(0);
                cell.setMinimumWidth(0);
                cell.setPadding(0,0,0,0);
                cell.setTextColor(Color.WHITE);

                cell.setOnClickListener(v -> {
                    board[row][col]=!board[row][col];
                    redraw();
                    result.setText("Поле изменено");
                });

                grid.addView(cell,p);
            }
        }

        root.addView(grid);

        TextView figures = new TextView(this);
        figures.setText(
            "\nФигуры со скриншота:\n" +
            "  1       2       3\n" +
            "■        ■      ■\n" +
            "■■      ■■      ■\n" +
            "■        ■      ■■■\n"
        );
        figures.setTypeface(android.graphics.Typeface.MONOSPACE);
        figures.setTextSize(17);
        figures.setTextColor(Color.WHITE);
        figures.setGravity(Gravity.CENTER);
        root.addView(figures);

        calculate = new Button(this);
        calculate.setText("РАССЧИТАТЬ ХОДЫ");
        calculate.setTextColor(Color.WHITE);
        calculate.setBackgroundColor(Color.parseColor("#169B55"));
        calculate.setOnClickListener(v -> solve());
        root.addView(calculate);

        result = new TextView(this);
        result.setTextColor(Color.YELLOW);
        result.setTextSize(18);
        result.setGravity(Gravity.CENTER);
        result.setPadding(10,30,10,30);
        root.addView(result);

        Button example = new Button(this);
        example.setText("ЗАГРУЗИТЬ МОЙ СКРИНШОТ");
        example.setOnClickListener(v -> loadExample());
        root.addView(example);

        Button clear = new Button(this);
        clear.setText("ОЧИСТИТЬ ПОЛЕ");
        clear.setOnClickListener(v -> {
            board=new boolean[8][8];
            redraw();
            result.setText("Поле очищено");
        });
        root.addView(clear);

        loadExample();
    }

    void loadExample(){
        String[] data={
            "00101101",
            "00000011",
            "01011100",
            "01011111",
            "01000111",
            "01101010",
            "01001111",
            "01101000"
        };

        for(int r=0;r<8;r++)
            for(int c=0;c<8;c++)
                board[r][c]=data[r].charAt(c)=='1';

        redraw();
        result.setText("Поле со скриншота загружено");
    }

    void redraw(){
        for(int r=0;r<8;r++){
            for(int c=0;c<8;c++){
                cells[r][c].setBackgroundColor(
                    Color.parseColor(
                        board[r][c] ? "#4267C5" : "#282D40"
                    )
                );
                cells[r][c].setText("");
            }
        }
    }

    boolean[][] copy(boolean[][] source){
        boolean[][] out=new boolean[8][8];

        for(int i=0;i<8;i++)
            out[i]=source[i].clone();

        return out;
    }

    boolean fits(boolean[][] b,int s,int r,int c){
        for(int[] p:shapes[s]){
            int y=r+p[0];
            int x=c+p[1];

            if(y>=8 || x>=8 || b[y][x])
                return false;
        }
        return true;
    }

    int clearLines(boolean[][] b){
        boolean[] rows=new boolean[8];
        boolean[] cols=new boolean[8];

        int count=0;

        for(int i=0;i<8;i++){
            rows[i]=true;
            cols[i]=true;

            for(int j=0;j<8;j++){
                if(!b[i][j]) rows[i]=false;
                if(!b[j][i]) cols[i]=false;
            }

            if(rows[i]) count++;
            if(cols[i]) count++;
        }

        for(int r=0;r<8;r++)
            for(int c=0;c<8;c++)
                if(rows[r] || cols[c])
                    b[r][c]=false;

        return count;
    }

    void search(boolean[][] b,int used,int lines,
                ArrayList<int[]> moves){

        int score=moves.size()*100000+lines*1000;

        if(score>bestScore){
            bestScore=score;
            bestMoves=new ArrayList<>(moves);
        }

        if(used==7) return;

        for(int s=0;s<3;s++){
            if((used & (1<<s))!=0) continue;

            for(int r=0;r<8;r++){
                for(int c=0;c<8;c++){

                    if(!fits(b,s,r,c)) continue;

                    boolean[][] next=copy(b);

                    for(int[] p:shapes[s])
                        next[r+p[0]][c+p[1]]=true;

                    int cleared=clearLines(next);

                    moves.add(new int[]{s,r,c});

                    search(next,used|(1<<s),
                           lines+cleared,moves);

                    moves.remove(moves.size()-1);
                }
            }
        }
    }

    void solve(){
        redraw();

        boolean[][] snapshot=copy(board);

        calculate.setEnabled(false);
        result.setText("Ищу комбинации...");

        new Thread(() -> {
            bestScore=-1;
            bestMoves=new ArrayList<>();

            search(snapshot,0,0,new ArrayList<>());

            runOnUiThread(() -> {
                calculate.setEnabled(true);

                for(int r=0;r<8;r++)
                    for(int c=0;c<8;c++)
                        if(snapshot[r][c]!=board[r][c]){
                            result.setText(
                                "Поле изменилось. Повтори расчёт."
                            );
                            return;
                        }

                if(bestMoves.isEmpty()){
                    result.setText("Нет доступных ходов");
                    return;
                }

                int[] first=bestMoves.get(0);

                for(int[] p:shapes[first[0]]){
                    int r=first[1]+p[0];
                    int c=first[2]+p[1];

                    cells[r][c].setBackgroundColor(
                        Color.parseColor("#00C853")
                    );
                }

                StringBuilder text=new StringBuilder();

                text.append("Доступно ходов: ")
                    .append(bestMoves.size())
                    .append("\n");

                int n=1;

                for(int[] move:bestMoves){
                    text.append(n++)
                        .append(". Фигура ")
                        .append(move[0]+1)
                        .append(": ряд ")
                        .append(move[1]+1)
                        .append(", столбец ")
                        .append(move[2]+1)
                        .append("\n");
                }

                text.append("\nЗелёный — первый ход");

                result.setText(text.toString());
            });
        }).start();
    }
}
